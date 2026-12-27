package agent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;

/**
 * Records the methods whose declaring type starts with -Dpackage.name.
 *
 * package.name is one prefix (e.g. tools.descartes.teastore.) or, for projects
 * without a common package prefix (e.g. TrainTicket), a comma-separated list of
 * prefixes. A single prefix takes exactly the original path: one startsWith.
 */
@Aspect
public class MethodTimingAspect {

    /** The prefix when package.name holds one; null when it holds a list. */
    private static final String PACKAGE_NAME;
    /** The prefixes when package.name holds a list: sorted, none starting with another. */
    private static final String[] PREFIXES;

    static {
        String value = Recorder.required("package.name");
        if (value.indexOf(',') < 0) {
            PACKAGE_NAME = value;
            PREFIXES = null;
        } else {
            PACKAGE_NAME = null;
            PREFIXES = prefixFree(value.split(","));
        }
    }

    @Before("execution(* *(..)) && !within(agent..*)")
    public void before(JoinPoint.StaticPart joinPoint) {
        if (traced(joinPoint)) {
            Recorder.enter(joinPoint);
        }
    }

    @After("execution(* *(..)) && !within(agent..*)")
    public void after(JoinPoint.StaticPart joinPoint) {
        long end = System.nanoTime();
        if (traced(joinPoint)) {
            Recorder.exit(end);
        }
    }

    private static boolean traced(JoinPoint.StaticPart joinPoint) {
        String type = joinPoint.getSignature().getDeclaringTypeName();
        boolean inPackage = PREFIXES == null ? type.startsWith(PACKAGE_NAME) : startsWithAny(type);
        return inPackage && !type.contains("$MockitoMock$");
    }

    /**
     * Binary search, so that the cost grows with log(prefixes) and not with their number.
     * Since no prefix starts with another, a name that starts with some prefix starts with
     * the greatest prefix that is not greater than the name.
     */
    static boolean startsWithAny(String type) {
        int i = Arrays.binarySearch(PREFIXES, type);
        if (i >= 0) {
            return true;
        }
        int floor = -i - 2;
        return floor >= 0 && type.startsWith(PREFIXES[floor]);
    }

    /** Trims, sorts and drops the prefixes already covered by a shorter one. */
    static String[] prefixFree(String[] values) {
        List<String> sorted = new ArrayList<>();
        for (String v : values) {
            String p = v.trim();
            if (!p.isEmpty()) {
                sorted.add(p);
            }
        }
        if (sorted.isEmpty()) {
            throw new IllegalStateException("System property 'package.name' holds no prefix.");
        }
        Collections.sort(sorted);
        List<String> kept = new ArrayList<>();
        for (String p : sorted) {
            if (kept.isEmpty() || !p.startsWith(kept.get(kept.size() - 1))) {
                kept.add(p);
            }
        }
        return kept.toArray(new String[0]);
    }
}
