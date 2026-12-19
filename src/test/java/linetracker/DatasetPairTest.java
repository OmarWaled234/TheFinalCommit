package linetracker;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// loads the inventory_manager pair with FileLoader and checks ExactMatcher against the xml.
// paths are relative, so run it from the repo root (mvn test does)
class DatasetPairTest {

    private static final String DIR = "dataset/inventory_manager/";
    private static final String STOCK_DIR = "dataset/stock_tracker/";

    @Test
    void matchesEveryExpectedMappingInInventoryManagerPair() throws Exception {
        List<Line> oldLines = FileLoader.load(DIR + "InventoryManager_old.java");
        List<Line> newLines = FileLoader.load(DIR + "InventoryManager_new.java");

        Map<Integer, Integer> pred = new HashMap<>();
        for (LineMapping m : ExactMatcher.match(oldLines, newLines)) {
            pred.put(m.oldLine, m.newLines.get(0));
        }

        File xml = new File(DIR + "mappings.xml");
        NodeList expected = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(xml)
                .getElementsByTagName("mapping");
        assertTrue(expected.getLength() >= 10);

        for (int k = 0; k < expected.getLength(); k++) {
            Element e = (Element) expected.item(k);
            int old = Integer.parseInt(e.getAttribute("old"));
            int exp = Integer.parseInt(e.getAttribute("new"));
            // no mapping from us means -1, same as the xml uses for deleted lines
            assertEquals(exp, pred.getOrDefault(old, -1), "old line " + old);
        }
    }

    // stock_tracker has MODIFIED and SPLIT lines, so this one runs the exact pass first and then
    // ModifiedSplitMatcher on whatever is left. A split is written in the xml as new="23,24,25".
    @Test
    void matchesEveryExpectedMappingInStockTrackerPair() throws Exception {
        List<Line> oldLines = FileLoader.load(STOCK_DIR + "StockTracker_old.java");
        List<Line> newLines = FileLoader.load(STOCK_DIR + "StockTracker_new.java");

        List<LineMapping> predicted = new ArrayList<>(ExactMatcher.match(oldLines, newLines));
        predicted.addAll(new ModifiedSplitMatcher().match(oldLines, newLines, predicted));

        Map<Integer, LineMapping> byOld = new HashMap<>();
        for (LineMapping m : predicted) {
            byOld.put(m.oldLine, m);
        }

        NodeList expected = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File(STOCK_DIR + "mappings.xml"))
                .getElementsByTagName("mapping");
        assertTrue(expected.getLength() >= 10);

        for (int k = 0; k < expected.getLength(); k++) {
            Element e = (Element) expected.item(k);
            int old = Integer.parseInt(e.getAttribute("old"));
            List<Integer> exp = parseNewLines(e.getAttribute("new"));
            MappingType type = MappingType.valueOf(e.getAttribute("type"));

            LineMapping got = byOld.get(old);
            // no mapping from us means an empty list, same as new="-1" in the xml
            List<Integer> gotLines = got == null ? List.of() : got.newLines;
            assertEquals(exp, gotLines, "old line " + old);

            // the exact pass already checks UNCHANGED/MOVED by line number above;
            // for the new matcher also check that it picked the right kind of mapping
            if (type == MappingType.MODIFIED || type == MappingType.SPLIT) {
                assertNotNull(got, "old line " + old);
                assertEquals(type, got.type, "mapping type of old line " + old);
            }
        }
    }

    // "23,24,25" -> [23, 24, 25], "9" -> [9], "-1" -> []
    private static List<Integer> parseNewLines(String attr) {
        List<Integer> out = new ArrayList<>();
        for (String part : attr.split(",")) {
            int n = Integer.parseInt(part.trim());
            if (n > 0) {
                out.add(n);
            }
        }
        return out;
    }
}