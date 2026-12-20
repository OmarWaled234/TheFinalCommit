package linetracker;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

public class Main {
    static final String USAGE = String.join("\n",
            "Usage:",
            "  java -jar linetracker.jar                          open the window",
            "  java -jar linetracker.jar <old> <new> [options]    print the mappings",
            "",
            "Options:",
            "  -o, --output <file>   also save the mappings to <file>",
            "  -i, --ignore-case     ignore upper/lower case when matching",
            "  -h, --help            show this message");

    public static void main(String[] args) {
        if (args.length == 0 && !GraphicsEnvironment.isHeadless()) {
            TrackerWindow.open();
            return;
        }
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        List<String> files = new ArrayList<>();
        String output = null;
        boolean ignoreCase = false;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "-h", "--help" -> {
                    out.println(USAGE);
                    return 0;
                }
                case "-i", "--ignore-case" -> ignoreCase = true;
                case "-o", "--output" -> {
                    if (i + 1 >= args.length) {
                        err.println("Error: " + arg + " needs a file name");
                        return 2;
                    }
                    output = args[++i];
                }
                default -> {
                    if (arg.startsWith("-")) {
                        err.println("Error: unknown option " + arg);
                        err.println(USAGE);
                        return 2;
                    }
                    files.add(arg);
                }
            }
        }

        if (files.size() != 2) {
            err.println("Error: expected an old file and a new file, got " + files.size() + " file(s)");
            err.println(USAGE);
            return 2;
        }

        boolean previous = FileLoader.ignoreCase;
        FileLoader.ignoreCase = ignoreCase;
        try {
            List<LineMapping> mappings = new LineTracker().track(files.get(0), files.get(1));
            out.print(MappingExporter.toText(mappings));
            if (output != null) {
                MappingExporter.save(mappings, output);
                out.println("Saved to " + output);
            }
            return 0;
        } catch (IOException e) {
            err.println("Error: " + e.getMessage());
            return 1;
        } catch (RuntimeException e) {
            err.println("Error: matching failed (" + e + ")");
            return 1;
        } finally {
            FileLoader.ignoreCase = previous;
        }
    }
}
