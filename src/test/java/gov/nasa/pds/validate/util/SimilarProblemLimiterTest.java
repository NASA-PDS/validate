package gov.nasa.pds.validate.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URL;
import java.util.List;
import org.junit.jupiter.api.Test;
import gov.nasa.pds.tools.label.ExceptionType;
import gov.nasa.pds.tools.validate.ContentProblem;
import gov.nasa.pds.tools.validate.ProblemDefinition;
import gov.nasa.pds.tools.validate.ProblemType;
import gov.nasa.pds.tools.validate.ValidationProblem;

class SimilarProblemLimiterTest {
  private static final String LOCATION = "file:/data/product.xml";

  private final URL label = url(LOCATION);

  private static URL url(String location) {
    try {
      return new URL(location);
    } catch (java.net.MalformedURLException e) {
      throw new IllegalArgumentException(e);
    }
  }

  private ContentProblem problem(ExceptionType severity, ProblemType type, String dataFile) {
    return new ContentProblem(new ProblemDefinition(severity, type, "message"), url(dataFile),
        label);
  }

  @Test
  void keepsTheFirstProblemsAndOmitsTheRest() {
    SimilarProblemLimiter limiter = new SimilarProblemLimiter(2);

    boolean[] omitted = new boolean[6];
    for (int i = 0; i < omitted.length; i++) {
      omitted[i] = limiter.omit(LOCATION,
          problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/a.tab"));
    }

    assertEquals(List.of(false, false, true, true, true, true),
        List.of(omitted[0], omitted[1], omitted[2], omitted[3], omitted[4], omitted[5]));
    List<ValidationProblem> summaries = limiter.drainSummaries(LOCATION);
    assertEquals(1, summaries.size());
    assertTrue(summaries.get(0).getMessage().contains("4 additional similar warning(s)"));
    assertTrue(summaries.get(0).getMessage()
        .contains(ProblemType.BAD_LABEL_FILE_WARN.getKey()));
    assertEquals(ExceptionType.WARNING, summaries.get(0).getProblem().getSeverity());
  }

  @Test
  void reportsNothingWhenTheLimitIsNotExceeded() {
    SimilarProblemLimiter limiter = new SimilarProblemLimiter(10);

    for (int i = 0; i < 6; i++) {
      assertFalse(limiter.omit(LOCATION,
          problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/a.tab")));
    }

    assertTrue(limiter.drainSummaries(LOCATION).isEmpty());
  }

  @Test
  void anchorsTheSummaryToTheLabelNotTheFirstDataFile() {
    SimilarProblemLimiter limiter = new SimilarProblemLimiter(1);

    limiter.omit(LOCATION,
        problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/a.tab"));
    limiter.omit(LOCATION,
        problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/b.tab"));
    limiter.omit(LOCATION,
        problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/c.tab"));

    List<ValidationProblem> summaries = limiter.drainSummaries(LOCATION);
    assertEquals(1, summaries.size());
    assertEquals(label, summaries.get(0).getTarget().getUrl());
    assertTrue(summaries.get(0).getMessage().contains("2 additional similar warning(s)"));
  }

  @Test
  void neverOmitsErrorsFatalsOrDebugDiagnostics() {
    SimilarProblemLimiter limiter = new SimilarProblemLimiter(1);

    for (ExceptionType severity : new ExceptionType[] {ExceptionType.ERROR, ExceptionType.FATAL,
        ExceptionType.DEBUG}) {
      for (int i = 0; i < 3; i++) {
        assertFalse(limiter.omit(LOCATION,
            problem(severity, ProblemType.BAD_LABEL_FILE_ERROR, "file:/data/a.tab")));
      }
    }

    assertTrue(limiter.drainSummaries(LOCATION).isEmpty());
  }

  @Test
  void countsEachProblemTypeAndEachProductSeparately() {
    SimilarProblemLimiter limiter = new SimilarProblemLimiter(1);
    String other = "file:/data/other.xml";

    assertFalse(limiter.omit(LOCATION,
        problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/a.tab")));
    assertFalse(limiter.omit(LOCATION,
        problem(ExceptionType.INFO, ProblemType.BAD_LABEL_FILE_ERROR, "file:/data/a.tab")));
    assertFalse(limiter.omit(other,
        problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/a.tab")));
    assertTrue(limiter.omit(LOCATION,
        problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/a.tab")));

    assertEquals(1, limiter.drainSummaries(LOCATION).size());
    assertTrue(limiter.drainSummaries(other).isEmpty());
  }

  @Test
  void keepsTheSeverityWhenOneProblemTypeIsReportedAtTwoSeverities() {
    SimilarProblemLimiter limiter = new SimilarProblemLimiter(2);

    for (int i = 0; i < 2; i++) {
      assertFalse(limiter.omit(LOCATION,
          problem(ExceptionType.INFO, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/a.tab")));
    }
    for (int i = 0; i < 3; i++) {
      limiter.omit(LOCATION,
          problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/a.tab"));
    }

    List<ValidationProblem> summaries = limiter.drainSummaries(LOCATION);
    assertEquals(1, summaries.size());
    assertEquals(ExceptionType.WARNING, summaries.get(0).getProblem().getSeverity());
    assertTrue(summaries.get(0).getMessage().contains("1 additional similar warning(s)"));
  }

  @Test
  void anchorsProblemsWithoutALabelToTheProductLocation() {
    SimilarProblemLimiter limiter = new SimilarProblemLimiter(1);

    for (String schema : new String[] {"file:/schemas/a.xsd", "file:/schemas/b.xsd"}) {
      limiter.omit(LOCATION, new ValidationProblem(
          new ProblemDefinition(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "message"),
          url(schema)));
    }

    List<ValidationProblem> summaries = limiter.drainSummaries(LOCATION);
    assertEquals(1, summaries.size());
    assertEquals(label, summaries.get(0).getTarget().getUrl());
  }

  @Test
  void doesNothingWhenTheLimitIsZero() {
    SimilarProblemLimiter limiter = new SimilarProblemLimiter(0);

    for (int i = 0; i < 5; i++) {
      assertFalse(limiter.omit(LOCATION,
          problem(ExceptionType.WARNING, ProblemType.BAD_LABEL_FILE_WARN, "file:/data/a.tab")));
    }

    assertTrue(limiter.drainSummaries(LOCATION).isEmpty());
  }
}
