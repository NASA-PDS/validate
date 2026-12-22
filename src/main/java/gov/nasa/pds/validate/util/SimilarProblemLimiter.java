package gov.nasa.pds.validate.util;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import gov.nasa.pds.tools.label.ExceptionType;
import gov.nasa.pds.tools.validate.ContentProblem;
import gov.nasa.pds.tools.validate.ProblemType;
import gov.nasa.pds.tools.validate.ValidationProblem;

/**
 * Limits how many warnings and infos of the same problem type are reported for one product.
 *
 * <p>
 * Problems are counted separately for each severity and problem type, because one problem type can
 * be reported at more than one severity. Errors, fatal problems and debug diagnostics are never
 * omitted. A limit of zero or less turns the limiting off.
 */
public class SimilarProblemLimiter {
  /** Running count of problems of one severity and type, with the first one as a sample. */
  private static class Tally {
    private final ValidationProblem sample;
    private long count;

    Tally(ValidationProblem sample) {
      this.sample = sample;
    }
  }

  private final long limit;
  private final Map<String, Map<ExceptionType, Map<ProblemType, Tally>>> tallies =
      new HashMap<>();

  public SimilarProblemLimiter(long limit) {
    this.limit = limit;
  }

  /**
   * Counts a problem and tells whether it exceeds the limit.
   *
   * @param location the product the problem belongs to.
   * @param problem the problem to count.
   * @return true if the problem must be omitted from the report.
   */
  public boolean omit(String location, ValidationProblem problem) {
    if (limit <= 0) {
      return false;
    }
    ExceptionType problemSeverity = problem.getProblem().getSeverity();
    if (problemSeverity != ExceptionType.WARNING && problemSeverity != ExceptionType.INFO) {
      return false;
    }
    Tally tally = tallies.computeIfAbsent(location, k -> new EnumMap<>(ExceptionType.class))
        .computeIfAbsent(problemSeverity, k -> new EnumMap<>(ProblemType.class))
        .computeIfAbsent(problem.getProblem().getType(), k -> new Tally(problem));
    tally.count++;
    return tally.count > limit;
  }

  /**
   * Returns one summary problem for each severity and problem type that had problems omitted at a
   * location, and forgets the counts for that location. Each summary is anchored to the product
   * label, or to the product location when the problem does not come from a label's content, and
   * gives the number of omitted problems.
   *
   * @param location the product to summarize.
   * @return the summary problems, empty if nothing was omitted.
   */
  public List<ValidationProblem> drainSummaries(String location) {
    List<ValidationProblem> summaries = new ArrayList<>();
    Map<ExceptionType, Map<ProblemType, Tally>> bySeverity = tallies.remove(location);
    if (bySeverity == null) {
      return summaries;
    }
    URL productUrl = toUrl(location);
    for (Map<ProblemType, Tally> byType : bySeverity.values()) {
      for (Tally tally : byType.values()) {
        long omitted = tally.count - limit;
        if (omitted > 0) {
          summaries.add(summarize(tally.sample, omitted, productUrl));
        }
      }
    }
    return summaries;
  }

  private ValidationProblem summarize(ValidationProblem sample, long omitted, URL productUrl) {
    String message = omitted + " additional similar "
        + sample.getProblem().getSeverity().getName().toLowerCase() + "(s) of type "
        + sample.getProblem().getType().getKey() + " omitted (--max-similar-warnings " + limit
        + ")";
    if (sample instanceof ContentProblem contentProblem && contentProblem.getLabel() != null) {
      return new ValidationProblem(sample.getProblem(), contentProblem.getLabel(), message);
    }
    if (productUrl != null) {
      return new ValidationProblem(sample.getProblem(), productUrl, message);
    }
    return new ValidationProblem(sample.getProblem(), sample.getTarget(), message);
  }

  private static URL toUrl(String location) {
    try {
      return new URL(location);
    } catch (MalformedURLException _) {
      return null;
    }
  }
}
