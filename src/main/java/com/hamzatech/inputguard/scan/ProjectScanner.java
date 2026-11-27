package com.hamzatech.inputguard.scan;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.hamzatech.inputguard.Markers;
import com.hamzatech.inputguard.NameHints;
import com.hamzatech.inputguard.scan.ScanReport.Finding;
import com.hamzatech.inputguard.scan.ScanReport.Kind;

/**
 * Reads a project's FXML and Java sources and lists the numeric fields nobody marked.
 *
 * <p>A field counts as numeric when the code says so: its text is passed to {@code Integer.parseInt},
 * {@code new BigDecimal} and the like, directly or through the project's own parsing methods
 * (a method such as {@code Ui.parseNumber(String)} is recognised by what its body does).
 * Field names are only used for a second, softer list.
 *
 * <p>The scan reads source text; it does not compile or run the project.
 *
 * <pre>{@code
 * @Test
 * void numericFieldsAreGuarded() {
 *     ProjectScanner.scan(Path.of(".")).assertClean();
 * }
 * }</pre>
 */
public final class ProjectScanner {

    /**
     * @param requireInstall report a project that never calls {@code InputGuard.install()}; turn off
     *                       for a module whose application class lives in another module
     */
    public record Options(boolean requireInstall) {
        public static Options defaults() {
            return new Options(true);
        }
    }

    private static final Set<String> SKIP_DIRS = Set.of("target", "build", "out", "bin", "dist",
            "node_modules", ".git", ".idea", ".gradle", ".mvn", ".settings");

    // ---- FXML
    private static final Pattern FXML_COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
    private static final String ATTR = "[\\w:.-]+\\s*=\\s*(?:\"[^\"]*\"|'[^']*')";
    static final Pattern TAG = Pattern.compile("<([\\w.:]+)((?:\\s+" + ATTR + ")*+)\\s*(/?)>");
    static final Pattern ATTRIBUTE = Pattern.compile("([\\w:.-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')");
    private static final Pattern CONTROLLER = Pattern.compile("fx:controller\\s*=\\s*[\"']([^\"']+)[\"']");
    private static final Pattern NESTED_STYLE = Pattern.compile("<styleClass>(.*?)</styleClass>", Pattern.DOTALL);
    private static final Pattern FX_VALUE = Pattern.compile("fx:value\\s*=\\s*[\"']([^\"']*)[\"']");

    // ---- Java
    private static final String THIS = "(?:this\\s*\\.\\s*)?";
    private static final String PARSE_FUNCTION =
            "\\b(Integer\\s*\\.\\s*(?:parseInt|valueOf|parseUnsignedInt)|Long\\s*\\.\\s*(?:parseLong|valueOf)"
                    + "|Short\\s*\\.\\s*parseShort|new\\s+BigInteger"
                    + "|Double\\s*\\.\\s*(?:parseDouble|valueOf)|Float\\s*\\.\\s*(?:parseFloat|valueOf)"
                    + "|new\\s+BigDecimal)\\s*\\(";
    private static final Pattern PARSE_START = Pattern.compile(PARSE_FUNCTION);
    private static final Pattern PARSE_CALL = Pattern.compile(
            PARSE_FUNCTION + "\\s*" + THIS + "(\\w+)\\s*(\\.\\s*getText\\s*\\(\\s*\\))?");
    private static final Pattern FIELD_DECL =
            Pattern.compile("\\b\\w*TextField\\s+((?:\\w+\\s*,\\s*)*\\w+)\\s*[;=]");
    private static final Pattern NEW_TEXT_FIELD = Pattern.compile("\\bnew\\s+\\w*TextField\\s*[(<]");
    private static final Pattern ALIAS = Pattern.compile(
            "\\b(?:String|var)\\s+(\\w+)\\s*=\\s*" + THIS + "(\\w+)\\s*\\.\\s*getText\\s*\\(\\s*\\)");
    private static final Pattern LOCAL_ASSIGN =
            Pattern.compile("\\b(?:String|var)\\s+(\\w+)\\s*=\\s*([^;]+);");
    private static final Pattern GET_TEXT_ARGUMENT =
            Pattern.compile(THIS + "(\\w+)\\s*\\.\\s*getText\\s*\\(\\s*\\).*", Pattern.DOTALL);
    private static final Pattern BARE_ARGUMENT = Pattern.compile(THIS + "(\\w+)");
    private static final Pattern INPUTS_CALL = Pattern.compile(
            "\\bInputs\\s*\\.\\s*(decimal|decimalOrNull|integer|integerOrNull|longValue|longOrNull)\\s*\\(\\s*"
                    + THIS + "(\\w+)\\s*\\)");
    /** Groups: 1 the marking method, 2 its opening parenthesis, 3 the field. */
    private static final Pattern MARK_API = Pattern.compile(
            "\\bInputGuard\\s*\\.\\s*(integer|decimal|freeText)\\s*(\\()\\s*" + THIS + "(\\w+)");
    private static final Pattern STRING_LITERAL = Pattern.compile("\"([^\"\\\\]*)\"");
    private static final Pattern MARK_STYLE = Pattern.compile(
            "\\b(\\w+)\\s*\\.\\s*getStyleClass\\s*\\(\\s*\\)\\s*\\.\\s*(?:add|addAll|setAll)\\s*\\(([^;]*)\\)\\s*;");
    private static final Pattern MARKER_LITERAL =
            Pattern.compile("\"(?:numeric|integer|decimal(?:-\\d{1,2})?|free-text)\"");
    private static final Pattern INSTALL = Pattern.compile("\\bInputGuard\\s*\\.\\s*(?:install|watch)\\s*\\(");
    private static final Pattern CLASS_DECL = Pattern.compile("\\bclass\\s+(\\w+)");
    private static final Pattern EXTENDS = Pattern.compile("\\s*extends\\s+([\\w.]+)");
    private static final Pattern NEW_DATE_PICKER =Pattern.compile("\\bnew\\s+\\w*DatePicker\\s*[(<]");
    private static final Pattern METHOD_DECL = Pattern.compile(
            "([\\w.]+(?:<[^(){};]*>)?(?:\\[\\])*)\\s+(\\w+)\\s*\\(([^(){};]*)\\)"
                    + "\\s*(?:throws\\s+[\\w.,\\s]+?)?\\s*\\{");
    private static final Pattern FACTORY_DECL = Pattern.compile(
            "\\b\\w*TextField\\s+(\\w+)\\s*\\(([^(){};]*)\\)\\s*(?:throws\\s+[\\w.,\\s]+?)?\\s*\\{");
    private static final Set<String> NOT_A_METHOD = Set.of("if", "for", "while", "switch", "catch",
            "synchronized", "try", "return", "new", "throw", "else", "do", "assert", "case");
    private static final Set<String> INTEGER_TYPES = Set.of("int", "Integer", "long", "Long", "short", "Short",
            "BigInteger", "OptionalInt", "OptionalLong");
    private static final Set<String> DECIMAL_TYPES = Set.of("BigDecimal", "double", "Double", "float", "Float",
            "OptionalDouble");
    private static final int MAX_CALL_LENGTH = 4000;

    private ProjectScanner() {
    }

    public static ScanReport scan(Path projectRoot) {
        return scan(projectRoot, Options.defaults());
    }

    public static ScanReport scan(Path projectRoot, Options options) {
        Path root = projectRoot.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            throw new IllegalArgumentException("not a directory: " + root);
        }
        List<Path> fxmlFiles = new ArrayList<>();
        List<Path> javaFiles = new ArrayList<>();
        collect(root, fxmlFiles, javaFiles);

        Map<Path, String> sources = new LinkedHashMap<>();
        for (Path file : javaFiles) {
            sources.put(file, stripComments(read(file)));
        }
        Map<String, List<Helper>> helpers = findHelpers(sources.values());
        Set<String> factories = findMarkingFactories(sources.values());

        List<JavaFile> java = new ArrayList<>();
        Map<String, List<JavaFile>> byClassName = new HashMap<>();
        boolean installed = false;
        int datePickers = 0;
        int textFieldsInCode = 0;
        for (Map.Entry<Path, String> source : sources.entrySet()) {
            JavaFile parsed = readJava(source.getKey(), source.getValue(), helpers, factories);
            java.add(parsed);
            byClassName.computeIfAbsent(parsed.className, k -> new ArrayList<>()).add(parsed);
            installed |= parsed.installs;
            datePickers += parsed.datePickers;
            textFieldsInCode += parsed.newTextFields;
        }

        int textFields = 0;
        int guarded = 0;
        int freeText = 0;
        List<Finding> confirmed = new ArrayList<>();
        List<Finding> mismatches = new ArrayList<>();
        List<Finding> suspects = new ArrayList<>();
        Set<String> matched = new HashSet<>(); // "java file#field" pairs that belong to an FXML field

        for (Path file : fxmlFiles) {
            FxmlFile fxml = readFxml(read(file));
            datePickers += fxml.datePickers;
            for (FxmlField field : fxml.fields) {
                textFields++;
                List<JavaFile> owners = owners(field, fxml, byClassName, java);
                Usage use = null;
                JavaFile useOwner = null;
                boolean markedInCode = false;
                for (JavaFile owner : owners) {
                    matched.add(owner.file + "#" + field.id);
                    if (use == null && owner.uses.containsKey(field.id)) {
                        use = owner.uses.get(field.id);
                        useOwner = owner;
                    }
                    markedInCode |= owner.marked.contains(field.id);
                }
                if (field.classes.contains(Markers.FREE_TEXT)) {
                    freeText++;
                } else if (markedInCode || field.classes.stream().anyMatch(Markers::isMarker)) {
                    guarded++;
                    if (use != null && use.integer && allowsDecimalPoint(field.id, field.classes, owners)) {
                        String evidence = "marked " + describeMarker(field.id, field.classes, owners) + ", read by "
                                + useOwner.file.getFileName() + ":" + use.line + " " + use.call;
                        mismatches.add(new Finding(Kind.MARKER_MISMATCH, file, field.line, field.id,
                                Markers.INTEGER, evidence, false));
                    }
                } else if (use != null) {
                    String evidence = useOwner.file.getFileName() + ":" + use.line + " " + use.call;
                    confirmed.add(new Finding(Kind.NUMERIC_UNMARKED, file, field.line, field.id,
                            use.marker(), evidence, !field.nestedStyleClass && !fxml.lossy));
                } else if (NameHints.looksNumeric(field.id)) {
                    suspects.add(new Finding(Kind.SUSPECT_BY_NAME, file, field.line, field.id, null, "", false));
                }
            }
        }

        // Fields built in code, or whose FXML is outside the scanned folder.
        for (JavaFile source : java) {
            for (Map.Entry<String, Usage> entry : source.uses.entrySet()) {
                String name = entry.getKey();
                if (matched.contains(source.file + "#" + name) || !source.textFields.contains(name)) {
                    continue;
                }
                Usage use = entry.getValue();
                if (source.marked.contains(name)) {
                    if (use.integer && allowsDecimalPoint(name, Set.of(), List.of(source))) {
                        String evidence = "marked " + describeMarker(name, Set.of(), List.of(source))
                                + ", read by " + use.call;
                        mismatches.add(new Finding(Kind.MARKER_MISMATCH, source.file, use.line, name,
                                Markers.INTEGER, evidence, false));
                    }
                    continue;
                }
                confirmed.add(new Finding(Kind.NUMERIC_UNMARKED, source.file, use.line, name, use.marker(),
                        use.call, false));
            }
        }

        List<Finding> findings = new ArrayList<>();
        boolean hasInputs = textFields > 0 || textFieldsInCode > 0 || datePickers > 0;
        if (options.requireInstall() && hasInputs && !installed) {
            findings.add(new Finding(Kind.GUARD_NOT_INSTALLED, root, 0, null, null, "", false));
        }
        findings.addAll(confirmed);
        findings.addAll(mismatches);
        findings.addAll(suspects);
        return new ScanReport(root, fxmlFiles.size(), javaFiles.size(), textFields, textFieldsInCode, guarded,
                freeText, datePickers, findings);
    }

    private static List<JavaFile> owners(FxmlField field, FxmlFile fxml, Map<String, List<JavaFile>> byClassName,
                                         List<JavaFile> java) {
        if (field.id == null) {
            return List.of();
        }
        List<JavaFile> controllers = fxml.controller == null ? null : byClassName.get(fxml.controller);
        if (controllers != null) {
            return withAncestors(controllers, byClassName);
        }
        // No fx:controller (set in code): fall back to every class that declares a field of that name.
        return java.stream().filter(j -> j.textFields.contains(field.id)).toList();
    }

    /**
     * The controllers followed by the project's classes they extend, nearest first: a base controller
     * often declares and reads the fields of every screen built on it. Classes outside the project are
     * not followed, and a cycle of {@code extends} stops at the first class seen twice.
     */
    private static List<JavaFile> withAncestors(List<JavaFile> controllers, Map<String, List<JavaFile>> byClassName) {
        List<JavaFile> all = new ArrayList<>(controllers);
        Set<JavaFile> seen = new HashSet<>(controllers);
        for (int i = 0; i < all.size(); i++) {
            String parent = all.get(i).superclass;
            if (parent == null) {
                continue;
            }
            for (JavaFile ancestor : byClassName.getOrDefault(parent, List.of())) {
                if (seen.add(ancestor)) {
                    all.add(ancestor);
                }
            }
        }
        return all;
    }

    /**
     * Whether the field takes a decimal point once the code has run. A call such as
     * {@code InputGuard.decimal(field, 2)} replaces the field's marker, so it decides; otherwise the FXML
     * style classes together with the ones the code adds decide, the same way the guard does.
     */
    private static boolean allowsDecimalPoint(String field, Collection<String> fxmlClasses, List<JavaFile> owners) {
        Boolean byCall = null;
        for (JavaFile owner : owners) {
            Boolean call = owner.decimalByCall.get(field);
            if (call != null) {
                byCall = call || Boolean.TRUE.equals(byCall);
            }
        }
        return byCall != null ? byCall : Markers.allowsDecimalPoint(classes(field, fxmlClasses, owners));
    }

    /** The marker as written, for the report: {@code InputGuard.decimal(txtPaid, 2)} or {@code "decimal-2"}. */
    private static String describeMarker(String field, Collection<String> fxmlClasses, List<JavaFile> owners) {
        for (JavaFile owner : owners) {
            String call = owner.decimalCalls.get(field);
            if (call != null) {
                return call;
            }
        }
        List<String> markers = classes(field, fxmlClasses, owners).stream().filter(Markers::isMarker).toList();
        return "\"" + String.join(", ", markers) + "\"";
    }

    private static List<String> classes(String field, Collection<String> fxmlClasses, List<JavaFile> owners) {
        List<String> classes = new ArrayList<>(fxmlClasses);
        for (JavaFile owner : owners) {
            classes.addAll(owner.addedClasses.getOrDefault(field, List.of()));
        }
        return classes;
    }

    // ------------------------------------------------------------------ files

    private static void collect(Path root, List<Path> fxmlFiles, List<Path> javaFiles) {
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    String name = dir.getFileName() == null ? "" : dir.getFileName().toString();
                    boolean skip = !dir.equals(root) && SKIP_DIRS.contains(name);
                    return skip ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    String name = file.getFileName().toString();
                    if (name.endsWith(".fxml")) {
                        fxmlFiles.add(file);
                    } else if (name.endsWith(".java") && !name.equals("module-info.java")
                            && !name.equals("package-info.java") && !isTestSource(root.relativize(file))) {
                        javaFiles.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException e) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Collections.sort(fxmlFiles);
        Collections.sort(javaFiles);
    }

    private static boolean isTestSource(Path relative) {
        for (int i = 0; i + 1 < relative.getNameCount(); i++) {
            if (relative.getName(i).toString().equals("src") && relative.getName(i + 1).toString().equals("test")) {
                return true;
            }
        }
        return false;
    }

    /** Lenient on purpose: a file in another encoding still yields its ASCII identifiers. */
    static String read(Path file) {
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ------------------------------------------------------------------ FXML

    private static final class FxmlFile {
        String controller;
        int datePickers;
        boolean lossy;
        final List<FxmlField> fields = new ArrayList<>();
    }

    private record FxmlField(String id, int line, Set<String> classes, boolean nestedStyleClass) {
    }

    private static FxmlFile readFxml(String raw) {
        FxmlFile result = new FxmlFile();
        result.lossy = raw.indexOf('\uFFFD') >= 0;
        String text = blank(FXML_COMMENT, raw);
        Matcher controller = CONTROLLER.matcher(text);
        if (controller.find()) {
            result.controller = simpleName(controller.group(1));
        }
        Matcher tag = TAG.matcher(text);
        while (tag.find()) {
            String element = simpleName(tag.group(1));
            if (element.endsWith("DatePicker")) {
                result.datePickers++;
            } else if (element.endsWith("TextField")) {
                Map<String, String> attributes = attributes(tag.group(2));
                Set<String> classes = new LinkedHashSet<>(splitClasses(attributes.get("styleClass")));
                boolean nested = false;
                if (tag.group(3).isEmpty()) { // the element has a body: look for <styleClass> children
                    int close = text.indexOf("</" + tag.group(1) + ">", tag.end());
                    if (close > 0) {
                        Matcher style = NESTED_STYLE.matcher(text.substring(tag.end(), close));
                        if (style.find()) {
                            nested = true;
                            Matcher value = FX_VALUE.matcher(style.group(1));
                            while (value.find()) {
                                classes.addAll(splitClasses(value.group(1)));
                            }
                        }
                    }
                }
                result.fields.add(new FxmlField(attributes.get("fx:id"), lineOf(text, tag.start()), classes, nested));
            }
        }
        return result;
    }

    static Map<String, String> attributes(String attributeText) {
        Map<String, String> map = new LinkedHashMap<>();
        Matcher m = ATTRIBUTE.matcher(attributeText);
        while (m.find()) {
            map.put(m.group(1), m.group(2) != null ? m.group(2) : m.group(3));
        }
        return map;
    }

    private static List<String> splitClasses(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return List.of(value.trim().split("[\\s,]+"));
    }

    // ------------------------------------------------------------------ the project's own parsing methods

    /** A method that parses its {@code paramIndex}-th argument as a number, such as Ui.parseNumber. */
    private record Helper(String name, int paramIndex, int paramCount, boolean integer) {
    }

    private record Method(String name, String returnType, List<String> paramNames, List<Boolean> textParam,
                          String body, int open, int close) {
    }

    /**
     * Finds the methods whose String or TextField parameter ends up in a number parser, following
     * calls from one such method to another (parseWholeNumber calling parseNumber).
     */
    private static Map<String, List<Helper>> findHelpers(Iterable<String> sources) {
        List<Method> methods = new ArrayList<>();
        for (String source : sources) {
            collectMethods(source, methods);
        }
        // numeric[m][i]: null = not numeric, TRUE = whole number, FALSE = decimal
        Map<Method, Boolean[]> numeric = new IdentityHashMap<>();
        for (Method method : methods) {
            numeric.put(method, new Boolean[method.paramNames.size()]);
        }
        Map<String, List<Helper>> known = new HashMap<>();
        boolean changed = true;
        for (int round = 0; changed && round < 5; round++) {
            changed = false;
            Pattern knownCalls = callPattern(known.keySet());
            for (Method method : methods) {
                Boolean[] state = numeric.get(method);
                for (int i = 0; i < state.length; i++) {
                    if (state[i] != null || !method.textParam.get(i)) {
                        continue;
                    }
                    Boolean kind = flowsIntoNumber(method, i, known, knownCalls);
                    if (kind != null) {
                        state[i] = kind;
                        known.computeIfAbsent(method.name, k -> new ArrayList<>())
                                .add(new Helper(method.name, i, state.length, kind));
                        changed = true;
                    }
                }
            }
        }
        // Calls are matched by name only, so keep a helper only when every method of that name and
        // arity agrees; otherwise a call to an unrelated overload would be read as number parsing.
        Map<String, List<Helper>> unambiguous = new HashMap<>();
        for (List<Helper> sameName : known.values()) {
            for (Helper helper : sameName) {
                boolean agreed = true;
                for (Method other : methods) {
                    if (other.name.equals(helper.name) && other.paramNames.size() == helper.paramCount
                            && other.textParam.get(helper.paramIndex)
                            && numeric.get(other)[helper.paramIndex] == null) {
                        agreed = false;
                    }
                }
                List<Helper> kept = unambiguous.computeIfAbsent(helper.name, k -> new ArrayList<>());
                boolean duplicate = kept.stream().anyMatch(h -> h.paramIndex == helper.paramIndex
                        && h.paramCount == helper.paramCount);
                if (agreed && !duplicate) {
                    kept.add(helper);
                }
            }
        }
        unambiguous.values().removeIf(List::isEmpty);
        return unambiguous;
    }

    private static void collectMethods(String source, List<Method> methods) {
        Matcher m = METHOD_DECL.matcher(source);
        while (m.find()) {
            String returnType = m.group(1);
            String name = m.group(2);
            if (NOT_A_METHOD.contains(returnType) || NOT_A_METHOD.contains(name)) {
                continue;
            }
            List<String> names = new ArrayList<>();
            List<Boolean> text = new ArrayList<>();
            boolean anyText = false;
            for (String param : splitTopLevel(m.group(3))) {
                String[] words = param.replaceAll("@\\w+", " ").replace("...", " ").trim().split("\\s+");
                if (words.length < 2) {
                    names.add(""); // keep positions aligned with the call's arguments
                    text.add(false);
                    continue;
                }
                String type = words[words.length - 2];
                boolean isText = type.equals("String") || type.equals("CharSequence")
                        || type.endsWith("TextField") || type.equals("TextInputControl");
                names.add(words[words.length - 1]);
                text.add(isText);
                anyText |= isText;
            }
            if (!anyText) {
                continue;
            }
            int open = m.end() - 1;
            int close = matchingBrace(source, open);
            if (close > open) {
                methods.add(new Method(name, simpleName(returnType), names, text,
                        source.substring(open, close + 1), open, close));
            }
        }
    }

    /**
     * Methods that build a text field and mark it before returning it, such as a private
     * {@code numberField()}. Every field created through one of them counts as marked.
     */
    private static Set<String> findMarkingFactories(Iterable<String> sources) {
        Map<String, Boolean> marks = new HashMap<>(); // true only while every method of that name marks
        for (String source : sources) {
            Matcher m = FACTORY_DECL.matcher(source);
            while (m.find()) {
                int open = m.end() - 1;
                int close = matchingBrace(source, open);
                if (close < 0) {
                    continue;
                }
                String body = source.substring(open, close + 1);
                boolean marking = MARK_API.matcher(body).find();
                Matcher style = MARK_STYLE.matcher(body);
                while (!marking && style.find()) {
                    marking = MARKER_LITERAL.matcher(style.group(2)).find();
                }
                marks.merge(m.group(1), marking, Boolean::logicalAnd);
            }
        }
        Set<String> factories = new HashSet<>();
        marks.forEach((name, marking) -> {
            if (marking) {
                factories.add(name);
            }
        });
        return factories;
    }

    /** @return TRUE for a whole number, FALSE for a decimal, null when the parameter is not parsed */
    private static Boolean flowsIntoNumber(Method method, int index, Map<String, List<Helper>> known,
                                           Pattern knownCalls) {
        String body = method.body;
        Set<String> carriers = new HashSet<>();
        carriers.add(method.paramNames.get(index));
        Matcher local = LOCAL_ASSIGN.matcher(body);
        while (local.find()) {
            if (mentions(local.group(2), carriers)) {
                carriers.add(local.group(1));
            }
        }
        Boolean kind = null;
        Matcher parse = PARSE_START.matcher(body);
        while (kind == null && parse.find()) {
            List<String> args = arguments(body, parse.end() - 1);
            if (args != null && !args.isEmpty() && mentions(args.get(0), carriers)) {
                kind = isIntegerParser(parse.group(1));
            }
        }
        if (kind == null && knownCalls != null) {
            Matcher call = knownCalls.matcher(body);
            while (kind == null && call.find()) {
                List<String> args = arguments(body, call.end() - 1);
                if (args == null) {
                    continue;
                }
                for (Helper helper : known.get(call.group(1))) {
                    if (helper.paramCount == args.size() && mentions(args.get(helper.paramIndex), carriers)) {
                        kind = helper.integer;
                        break;
                    }
                }
            }
        }
        if (kind == null) {
            return null;
        }
        // The return type says more than the parser used: parseWholeNumber may go through BigDecimal.
        if (INTEGER_TYPES.contains(method.returnType)) {
            return Boolean.TRUE;
        }
        if (DECIMAL_TYPES.contains(method.returnType)) {
            return Boolean.FALSE;
        }
        return kind;
    }

    private static Pattern callPattern(Set<String> names) {
        if (names.isEmpty()) {
            return null;
        }
        StringBuilder b = new StringBuilder("\\b(");
        for (String name : names) {
            b.append(Pattern.quote(name)).append('|');
        }
        b.setLength(b.length() - 1);
        return Pattern.compile(b.append(")\\s*\\(").toString());
    }

    private static boolean mentions(String expression, Set<String> names) {
        Matcher word = Pattern.compile("[A-Za-z_]\\w*").matcher(expression);
        while (word.find()) {
            if (names.contains(word.group())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isIntegerParser(String call) {
        String compact = call.replaceAll("\\s+", "");
        return !(compact.startsWith("Double") || compact.startsWith("Float") || compact.endsWith("BigDecimal"));
    }

    // ------------------------------------------------------------------ Java

    private static final class JavaFile {
        final Path file;
        final String className;
        /** Simple name of the class this file's class extends, or null. */
        String superclass;
        /** Names declared as text fields: fields and local variables, not method parameters. */
        final Set<String> textFields = new HashSet<>();
        /** Field name to the place its text is parsed as a number. */
        final Map<String, Usage> uses = new LinkedHashMap<>();
        final Set<String> marked = new HashSet<>();
        /** Field name to whether an {@code InputGuard.integer/decimal/freeText} call lets it take a decimal point. */
        final Map<String, Boolean> decimalByCall = new HashMap<>();
        /** Field name to the {@code InputGuard.decimal(...)} call that marks it, as written. */
        final Map<String, String> decimalCalls = new HashMap<>();
        /** Field name to the style classes the code adds with {@code getStyleClass().add(...)}. */
        final Map<String, List<String>> addedClasses = new HashMap<>();
        boolean installs;
        int datePickers;
        int newTextFields;

        JavaFile(Path file) {
            this.file = file;
            String name = file.getFileName().toString();
            this.className = name.substring(0, name.length() - ".java".length());
        }

        /** A field read both as a whole number and as a decimal must be a whole number. */
        void addUse(String field, Usage use) {
            Usage existing = uses.get(field);
            if (existing == null || (use.integer && !existing.integer)) {
                uses.put(field, use);
            }
        }
    }

    private record Usage(boolean integer, int line, String call) {
        String marker() {
            return integer ? Markers.INTEGER : Markers.DECIMAL;
        }
    }

    private record Alias(int position, String variable, String field) {
    }

    private static JavaFile readJava(Path file, String text, Map<String, List<Helper>> helpers,
                                     Set<String> factories) {
        JavaFile result = new JavaFile(file);
        List<Method> methods = new ArrayList<>();
        collectMethods(text, methods);

        Matcher declaration = FIELD_DECL.matcher(text);
        while (declaration.find()) {
            for (String name : declaration.group(1).split("\\s*,\\s*")) {
                result.textFields.add(name);
            }
        }

        List<Alias> aliases = new ArrayList<>();
        Matcher alias = ALIAS.matcher(text);
        while (alias.find()) {
            aliases.add(new Alias(alias.start(), alias.group(1), alias.group(2)));
        }

        Matcher parse = PARSE_CALL.matcher(text);
        while (parse.find()) {
            String call = parse.group(1).replaceAll("\\s+", "").replace("new", "new ");
            String name = parse.group(2);
            // parseInt(txtQty.getText()) names the field; parseInt(s) needs "String s = txtQty.getText()".
            String field = parse.group(3) != null ? name : aliasedField(aliases, name, parse.start());
            if (field != null && !isOwnParameter(methods, field, parse.start())) {
                result.addUse(field, new Usage(isIntegerParser(call), lineOf(text, parse.start()), call));
            }
        }
        Matcher inputs = INPUTS_CALL.matcher(text);
        while (inputs.find()) {
            boolean integer = !inputs.group(1).startsWith("decimal");
            if (!isOwnParameter(methods, inputs.group(2), inputs.start())) {
                result.addUse(inputs.group(2),
                        new Usage(integer, lineOf(text, inputs.start()), "Inputs." + inputs.group(1)));
            }
        }
        Pattern helperCalls = callPattern(helpers.keySet());
        if (helperCalls != null) {
            Matcher call = helperCalls.matcher(text);
            while (call.find()) {
                List<String> args = arguments(text, call.end() - 1);
                if (args == null) {
                    continue;
                }
                for (Helper helper : helpers.get(call.group(1))) {
                    if (helper.paramCount != args.size()) {
                        continue;
                    }
                    String field = fieldOf(args.get(helper.paramIndex), aliases, call.start());
                    if (field != null && !isOwnParameter(methods, field, call.start())) {
                        result.addUse(field,
                                new Usage(helper.integer, lineOf(text, call.start()), helper.name + "()"));
                    }
                }
            }
        }

        Matcher api = MARK_API.matcher(text);
        while (api.find()) {
            String field = api.group(3);
            result.marked.add(field);
            List<String> args = arguments(text, api.start(2));
            // decimal(field, 0) takes no decimal point, just like the decimal-0 marker.
            boolean decimal = api.group(1).equals("decimal")
                    && !(args != null && args.size() == 2 && args.get(1).equals("0"));
            result.decimalByCall.merge(field, decimal, Boolean::logicalOr);
            if (decimal) {
                result.decimalCalls.putIfAbsent(field,
                        "InputGuard.decimal(" + (args == null ? field : String.join(", ", args)) + ")");
            }
        }
        Matcher style = MARK_STYLE.matcher(text);
        while (style.find()) {
            if (MARKER_LITERAL.matcher(style.group(2)).find()) {
                result.marked.add(style.group(1));
                Matcher literal = STRING_LITERAL.matcher(style.group(2));
                while (literal.find()) {
                    result.addedClasses.computeIfAbsent(style.group(1), k -> new ArrayList<>()).add(literal.group(1));
                }
            }
        }

        if (!factories.isEmpty()) {
            StringBuilder names = new StringBuilder();
            for (String factory : factories) {
                names.append(names.length() == 0 ? "" : "|").append(Pattern.quote(factory));
            }
            Matcher built = Pattern.compile("\\b(\\w+)\\s*=\\s*(?:[\\w.]+\\s*\\.\\s*)?(?:" + names + ")\\s*\\(")
                    .matcher(text);
            while (built.find()) {
                result.marked.add(built.group(1));
            }
        }

        result.superclass = superclass(text, result.className);
        result.installs = INSTALL.matcher(text).find();
        result.datePickers = count(NEW_DATE_PICKER, text);
        result.newTextFields = count(NEW_TEXT_FIELD, text);
        return result;
    }

    /**
     * The simple name of the class that {@code className} extends, skipping its own type parameters:
     * {@code class Box<T extends Number> extends Base<T>} gives {@code Base}.
     */
    static String superclass(String text, String className) {
        Matcher declaration = CLASS_DECL.matcher(text);
        while (declaration.find()) {
            if (!declaration.group(1).equals(className)) {
                continue;
            }
            int i = declaration.end();
            while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
                i++;
            }
            if (i < text.length() && text.charAt(i) == '<') {
                int depth = 0;
                for (; i < text.length(); i++) {
                    char c = text.charAt(i);
                    if (c == '<') {
                        depth++;
                    } else if (c == '>' && --depth == 0) {
                        i++;
                        break;
                    }
                }
            }
            Matcher parent = EXTENDS.matcher(text).region(i, text.length());
            return parent.lookingAt() ? simpleName(parent.group(1)) : null;
        }
        return null;
    }

    /**
     * True when {@code name} is a parameter of the method around {@code position}: inside
     * {@code double parse(TextField field)} the name "field" is not a field of the screen.
     */
    private static boolean isOwnParameter(List<Method> methods, String name, int position) {
        for (Method method : methods) {
            if (position > method.open && position < method.close && method.paramNames.contains(name)) {
                return true;
            }
        }
        return false;
    }

    /** The field an argument such as {@code price.getText().trim()}, {@code price} or an alias stands for. */
    private static String fieldOf(String argument, List<Alias> aliases, int position) {
        Matcher getText = GET_TEXT_ARGUMENT.matcher(argument);
        if (getText.matches()) {
            return getText.group(1);
        }
        Matcher bare = BARE_ARGUMENT.matcher(argument);
        if (bare.matches()) {
            String aliased = aliasedField(aliases, bare.group(1), position);
            return aliased != null ? aliased : bare.group(1);
        }
        return null;
    }

    /** The field behind a local variable, taking the closest assignment above the use. */
    private static String aliasedField(List<Alias> aliases, String variable, int position) {
        String field = null;
        for (Alias alias : aliases) {
            if (alias.position() < position && alias.variable().equals(variable)) {
                field = alias.field();
            }
        }
        return field;
    }

    // ------------------------------------------------------------------ text helpers

    /** Blanks comments, keeping string literals, line breaks and every offset. */
    static String stripComments(String source) {
        StringBuilder b = new StringBuilder(source);
        int length = source.length();
        int i = 0;
        while (i < length) {
            char c = source.charAt(i);
            if (c == '"' || c == '\'') {
                i = endOfLiteral(source, i) + 1;
            } else if (c == '/' && i + 1 < length && source.charAt(i + 1) == '/') {
                while (i < length && source.charAt(i) != '\n' && source.charAt(i) != '\r') {
                    b.setCharAt(i++, ' ');
                }
            } else if (c == '/' && i + 1 < length && source.charAt(i + 1) == '*') {
                int end = source.indexOf("*/", i + 2);
                end = end < 0 ? length : end + 2;
                for (; i < end; i++) {
                    if (source.charAt(i) != '\n' && source.charAt(i) != '\r') {
                        b.setCharAt(i, ' ');
                    }
                }
            } else {
                i++;
            }
        }
        return b.toString();
    }

    /** Index of the quote that closes the literal opening at {@code open}; the line end if unterminated. */
    private static int endOfLiteral(String text, int open) {
        char quote = text.charAt(open);
        if (quote == '"' && text.startsWith("\"\"\"", open)) {
            int end = text.indexOf("\"\"\"", open + 3);
            return end < 0 ? text.length() - 1 : end + 2;
        }
        for (int i = open + 1; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\') {
                i++;
            } else if (c == quote || c == '\n') {
                return i;
            }
        }
        return text.length() - 1;
    }

    /** The arguments of the call whose opening parenthesis is at {@code open}, or null if it never closes. */
    static List<String> arguments(String text, int open) {
        List<String> args = new ArrayList<>();
        int depth = 0;
        int start = open + 1;
        int limit = Math.min(text.length(), open + MAX_CALL_LENGTH);
        for (int i = open; i < limit; i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') {
                i = endOfLiteral(text, i);
            } else if (c == '(' || c == '[' || c == '{') {
                depth++;
            } else if (c == ')' || c == ']' || c == '}') {
                if (--depth == 0) {
                    String last = text.substring(start, i).trim();
                    if (!last.isEmpty() || !args.isEmpty()) {
                        args.add(last);
                    }
                    return args;
                }
            } else if (c == ',' && depth == 1) {
                args.add(text.substring(start, i).trim());
                start = i + 1;
            }
        }
        return null;
    }

    private static int matchingBrace(String text, int open) {
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') {
                i = endOfLiteral(text, i);
            } else if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    /** Splits a parameter list on the commas that are not inside generic brackets. */
    private static List<String> splitTopLevel(String parameters) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < parameters.length(); i++) {
            char c = parameters.charAt(i);
            if (c == '<') {
                depth++;
            } else if (c == '>') {
                depth--;
            } else if (c == ',' && depth == 0) {
                parts.add(parameters.substring(start, i));
                start = i + 1;
            }
        }
        if (!parameters.substring(start).isBlank()) {
            parts.add(parameters.substring(start));
        }
        return parts;
    }

    private static int count(Pattern pattern, String text) {
        int count = 0;
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            count++;
        }
        return count;
    }

    /** Replaces every match with spaces, keeping line breaks, so offsets and line numbers stay valid. */
    static String blank(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        if (!m.find()) {
            return text;
        }
        StringBuilder b = new StringBuilder(text);
        do {
            for (int i = m.start(); i < m.end(); i++) {
                if (b.charAt(i) != '\n' && b.charAt(i) != '\r') {
                    b.setCharAt(i, ' ');
                }
            }
        } while (m.find());
        return b.toString();
    }

    static String simpleName(String qualified) {
        String name = qualified;
        int generic = name.indexOf('<');
        if (generic >= 0) {
            name = name.substring(0, generic);
        }
        int dot = Math.max(name.lastIndexOf('.'), name.lastIndexOf(':'));
        return dot < 0 ? name : name.substring(dot + 1);
    }

    private static int lineOf(String text, int offset) {
        int line = 1;
        for (int i = 0; i < offset; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }
}
