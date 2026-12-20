/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2023 University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific
 * language governing permissions and limitations under the License.
 *
 * $Id$
 */
package nl.utwente.groove.test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.experimental.categories.Category;

import nl.utwente.groove.gui.Imager;
import nl.utwente.groove.gui.view.GraphBackend;
import nl.utwente.groove.util.FileType;

/**
 * Test for the Imager command-line facility
 * @author Arend Rensink
 * @version $Revision$
 */
@Category(SlowTest.class)
@SuppressWarnings("javadoc")
public class ImagerTest {
    private final static String TEST_DIR = "junit/samples/ferryman.gps";
    private final static String OUTPUT_DIR = "junit/try";

    private Set<String> graphFiles;

    @Before
    public void setUp() {
        this.graphFiles = new TreeSet<>();
        File[] files = new File(TEST_DIR).listFiles(FileType.GRAPHS.getFilter());
        assert files != null; // TEST_DIR is a checked-in fixture directory
        for (File file : files) {
            this.graphFiles.add(file.getName());
        }
        new File(OUTPUT_DIR).mkdir();
    }

    @After
    public void tearDown() {
        // the test itself may already have deleted the output directory
        File[] files = new File(OUTPUT_DIR).listFiles();
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
        new File(OUTPUT_DIR).delete();
    }

    @Test
    public void testPng() {
        test(FileType.PNG);
    }

    @Test
    public void testPdf() {
        test(FileType.PDF);
    }

    @Test
    public void testSvg() {
        test(FileType.SVG);
    }

    @Test
    public void testTikz() {
        test(FileType.TIKZ);
    }

    /**
     * A backend requested on the command line that is not on the class path (the yFiles
     * backend is never on the class path of the main project) gives way to the default
     * one, with a warning on standard output; the images are still made.
     */
    @Test
    public void testUnavailableBackend() {
        PrintStream out = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true));
        try {
            test(FileType.PNG, "-b", GraphBackend.YFILES);
        } finally {
            System.setOut(out);
        }
        String output = captured.toString();
        Assert.assertTrue(output, output.startsWith("Warning: "));
        Assert.assertTrue(output, output.contains("'" + GraphBackend.JGRAPH + "'"));
    }

    /** Tests the layout option (gh #941) on a graph without stored layout, the nodes
     * of which start out at random positions: under the forest layouter, which does
     * not depend on those positions, the image is the same every time.
     */
    @Test
    public void testLayoutOption() throws Exception {
        Path graph = createUnplaced();
        String forest = imageTikz(graph, "-l", "forest");
        Assert.assertTrue(forest.contains("\\node"));
        Assert.assertEquals(forest, imageTikz(graph, "-l", "forest"));
        // the other layouts start from the random positions, so only their working is tested
        imageTikz(graph, "-l", "spring");
        imageTikz(graph);
        // the option overrides a stored layout
        Path stored = Path.of(TEST_DIR, START_GRAPH);
        Assert.assertNotEquals(imageTikz(stored), imageTikz(stored, "-l", "forest"));
        Assert.assertEquals(imageTikz(stored), imageTikz(stored));
    }

    /** A user value is imaged by its custom display string (gh #948),
     * except in the editor view, which shows its constructor term.
     */
    @Test
    public void testUserDisplay() throws Exception {
        Path graph = Path.of(USER_DISPLAY_DIR, START_GRAPH);
        String image = imageTikz(graph);
        Assert.assertTrue(image, image.contains(USER_DISPLAY));
        Assert.assertFalse(image, image.contains(USER_TERM));
        String editorImage = imageTikz(graph, "-e");
        Assert.assertTrue(editorImage, editorImage.contains(USER_TERM));
        Assert.assertFalse(editorImage, editorImage.contains(USER_DISPLAY));
    }

    /** A graph outside a grammar is imaged in the context of the grammar given by the
     * grammar option (gh #968), with the same result as when it is part of that grammar.
     */
    @Test
    public void testGrammarOption() throws Exception {
        for (String grammar : List.of(USER_DISPLAY_DIR, TYPED_DIR)) {
            Path graph = Path.of(grammar, START_GRAPH);
            Path dir = Files.createTempDirectory("imager");
            String expected = imageTikz(graph);
            for (String name : List.of("start.gst", "start.gxl")) {
                Path loose = Files.copy(graph, dir.resolve(name));
                Assert.assertEquals(expected, imageTikz(loose, "-g", grammar));
                Assert.assertEquals(expected, imageTikz(loose, "--grammar", grammar));
                // the default extension of the grammar can be omitted
                Assert
                    .assertEquals(expected,
                                  imageTikz(loose, "-g", FileType.GRAMMAR.stripExtension(grammar)));
                try {
                    imageTikz(loose);
                    Assert.fail("Graph outside a grammar should be refused without the option");
                } catch (IOException exc) {
                    String message = exc.getMessage();
                    Assert.assertNotNull(message);
                    Assert.assertTrue(message, message.contains("-g"));
                }
                Files.delete(loose);
            }
            Files.delete(dir);
        }
    }

    /** The grammar option takes precedence over the grammar that contains the graph. */
    @Test
    public void testGrammarOptionOverrides() throws Exception {
        Path graph = Path.of(USER_DISPLAY_DIR, START_GRAPH);
        // the user types of the graph are not known in the other grammar
        String image = imageTikz(graph, "-g", TEST_DIR);
        Assert.assertFalse(image, image.contains(USER_DISPLAY));
    }

    /** With the grammar option, the graphs in an arbitrary directory are imaged,
     * and other files are passed over, also a transition system in a {@code .gxl} file.
     */
    @Test
    public void testGrammarOptionDirectory() throws Exception {
        Path dir = Files.createTempDirectory("imager");
        Path start = Path.of(TYPED_DIR, START_GRAPH);
        Files.copy(start, dir.resolve("s0.gst"));
        Files.copy(start, dir.resolve("s1.gxl"));
        Files.writeString(dir.resolve("notes.txt"), "no graph");
        Path lts = dir.resolve("lts.gxl");
        Files.writeString(lts, Files.readString(start).replace("role=\"graph\"", "role=\"lts\""));
        Assert.assertTrue(Files.readString(lts).contains("role=\"lts\""));
        Imager
            .execute(new String[] {"-f", "tikz", "-v", "0", "-g", TYPED_DIR, dir.toString(),
                OUTPUT_DIR});
        String[] images = new File(OUTPUT_DIR).list();
        assert images != null; // OUTPUT_DIR was created in the setup
        Assert.assertEquals(Set.of("s0.gst.tikz", "s1.gxl.tikz"), Set.of(images));
        try {
            imageTikz(lts, "-g", TYPED_DIR);
            Assert.fail("A transition system by itself should be refused");
        } catch (IOException exc) {
            String message = exc.getMessage();
            Assert.assertNotNull(message);
            Assert.assertTrue(message, message.contains("not a graph resource"));
        }
        for (String name : List.of("s0.gst", "s1.gxl", "notes.txt", "lts.gxl")) {
            Files.delete(dir.resolve(name));
        }
        Files.delete(dir);
    }

    @Test
    public void testUnknownLayout() {
        try {
            imageTikz(Path.of(TEST_DIR, START_GRAPH), "-l", "circle");
            Assert.fail("Unknown layout should be refused");
        } catch (Exception exc) {
            String message = exc.getMessage();
            Assert.assertNotNull(message);
            Assert.assertTrue(message, message.contains("Unknown layout"));
        }
    }

    /** Images a given graph as TikZ, with given additional options, and returns the result. */
    private String imageTikz(Path graph, String... options) throws Exception {
        File out = new File(OUTPUT_DIR, "layout" + FileType.TIKZ.getExtension());
        List<String> args = new ArrayList<>(List.of("-f", "tikz", "-v", "0"));
        args.addAll(List.of(options));
        args.add(graph.toString());
        args.add(out.toString());
        Imager.execute(args.toArray(new String[0]));
        return Files.readString(out.toPath());
    }

    /** Creates a temporary grammar with a copy of the start graph of the test grammar
     * that has no layout information, and returns the location of that copy.
     */
    private Path createUnplaced() throws IOException {
        Path grammar = Files
            .createDirectory(Files.createTempDirectory("imager").resolve("unplaced.gps"));
        String start = Files.readString(Path.of(TEST_DIR, START_GRAPH));
        Assert.assertTrue(start.contains(LAYOUT_ATTR));
        start = start.replaceAll("(?s)\\s*" + LAYOUT_ATTR + ".*?</attr>", "");
        Assert.assertFalse(start.contains(LAYOUT_ATTR));
        Path result = grammar.resolve(START_GRAPH);
        Files.writeString(result, start);
        grammar.toFile().deleteOnExit();
        result.toFile().deleteOnExit();
        return result;
    }

    private final static String START_GRAPH = "start.gst";
    /** Grammar whose start graph has a user value with a display string. */
    private final static String USER_DISPLAY_DIR = "junit/samples/user-display.gps";
    /** Grammar with a type graph. */
    private final static String TYPED_DIR = "junit/samples/inheritance.gps";
    /** Start of the display string of the user value in that start graph. */
    private final static String USER_DISPLAY = "walk ";
    /** Start of the constructor term of the user value in that start graph. */
    private final static String USER_TERM = "UserTypeDisplay(";
    private final static String LAYOUT_ATTR = "<attr name=\"layout\">";

    private void test(FileType type, String... options) {
        new File(OUTPUT_DIR).mkdir();
        try {
            List<String> args = new ArrayList<>();
            args.addAll(List.of("-f", type.getExtension().substring(1), "-v", "0"));
            args.addAll(List.of(options));
            args.addAll(List.of(TEST_DIR, OUTPUT_DIR));
            Imager.execute(args.toArray(new String[0]));
        } catch (Exception exc) {
            exc.printStackTrace();
            Assert.fail(exc.getMessage());
        }
        Set<String> imageFiles = new TreeSet<>();
        File[] files = new File(OUTPUT_DIR).listFiles();
        assert files != null; // OUTPUT_DIR was created above
        for (File file : files) {
            imageFiles.add(type.stripExtension(file.getName()));
        }
        Assert.assertEquals(this.graphFiles, imageFiles);
        new File(OUTPUT_DIR).delete();
    }
}
