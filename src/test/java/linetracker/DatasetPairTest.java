package linetracker;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// loads the inventory_manager pair with FileLoader and checks ExactMatcher against the xml.
// paths are relative, so run it from the repo root (mvn test does)
class DatasetPairTest {

    private static final String DIR = "dataset/inventory_manager/";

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
}
