package fr.maxlego08.menu.processor;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Filer;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.StandardLocation;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Writes {@value #INDEX} with one {@code <annotation>=<class binary name>} line for every type annotated with an
 * {@code @Auto*} annotation of {@value #ANNOTATION_PACKAGE}. The annotations are recognised by name, so a new
 * {@code @AutoX} is indexed without changing this processor, and the processor does not depend on zMenu's API.
 */
public class AutoIndexProcessor extends AbstractProcessor {

    public static final String INDEX = "META-INF/zmenu/auto.idx";
    public static final String ANNOTATION_PACKAGE = "fr.maxlego08.menu.api.annotation";

    private final Set<String> lines = new TreeSet<>();
    private final List<Element> originatingElements = new ArrayList<>();

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return Set.of("*");
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        for (TypeElement annotation : annotations) {
            if (!isAutoAnnotation(annotation)) continue;
            String annotationName = annotation.getQualifiedName().toString();
            for (Element element : roundEnv.getElementsAnnotatedWith(annotation)) {
                if (!element.getKind().isClass() && !element.getKind().isInterface()) continue;
                TypeElement type = (TypeElement) element;
                this.lines.add(annotationName + "=" + this.processingEnv.getElementUtils().getBinaryName(type));
                this.originatingElements.add(type);
            }
        }
        if (roundEnv.processingOver() && !this.lines.isEmpty()) this.write();
        return false;
    }

    private boolean isAutoAnnotation(TypeElement annotation) {
        String name = annotation.getQualifiedName().toString();
        if (!name.startsWith(ANNOTATION_PACKAGE + ".")) return false;
        String simpleName = name.substring(ANNOTATION_PACKAGE.length() + 1);
        return simpleName.startsWith("Auto") && simpleName.indexOf('.') < 0;
    }

    private void write() {
        Filer filer = this.processingEnv.getFiler();
        try {
            FileObject resource = filer.createResource(StandardLocation.CLASS_OUTPUT, "", INDEX, this.originatingElements.toArray(new Element[0]));
            try (Writer writer = new OutputStreamWriter(resource.openOutputStream(), StandardCharsets.UTF_8)) {
                for (String line : this.lines) {
                    writer.write(line);
                    writer.write('\n');
                }
            }
        } catch (IOException exception) {
            this.processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR, "Could not write " + INDEX + ": " + exception.getMessage());
        }
    }
}
