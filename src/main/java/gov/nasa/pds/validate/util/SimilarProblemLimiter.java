package gov.nasa.pds.validate.util;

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
 * Errors, fatal problems and debug diagnostics are never omitted. A limit of zero or less turns the
 * limiting off.
 */
public class SimilarProblemLimiter {
  /** Running count of problems of one type, with the first one as a sample. */
  private static class Tally {
    private final ValidationProblem sample;
    private final URL label;
    private long count;

    Tally(ValidationProblem sample, URL label) {
      this.sample = sample;
      this.label = label;
    }
  }

  private final long limit;
  private final Map<String, Map<ProblemType, Tally>> tallies = new HashMap<>();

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
    URL label = problem instanceof ContentProblem ? ((ContentProblem) problem).getLabel() : null;
    Tally tally = tallies.computeIfAbsent(location, k -> new EnumMap<>(ProblemType.class))
        .computeIfAbsent(problem.getProblem().getType(), k -> new Tally(problem, label));
    tally.count++;
    return tally.count > limit;
  }

  /**
   * Returns one summary problem for each problem type that had problems omitted at a location, and
   * forgets the counts for that location. Each summary is anchored to the product label and gives
   * the number of omitted problems.
   *
   * @param location the product to summarize.
   * @return the summary problems, empty if nothing was omitted.
   */
  public List<ValidationProblem> drainSummaries(String location) {
    List<ValidationProblem> summaries = new ArrayList<>();
    Map<ProblemType, Tally> byType = tallies.remove(location);
    if (byType == null) {
      return summaries;
    }
    for (Tally tally : byType.values()) {
      long omitted = tally.count - limit;
      if (omitted > 0) {
        String message = omitted + " additional similar "
            + tally.sample.getProblem().getSeverity().getName().toLowerCase() + "(s) of type "
            + tally.sample.getProblem().getType().getKey() + " omitted (--max-similar-warnings "
            + limit + ")";
        if (tally.label != null) {
          summaries.add(new ValidationProblem(tally.sample.getProblem(), tally.label, message));
        } else {
          summaries.add(
              new ValidationProblem(tally.sample.getProblem(), tally.sample.getTarget(), message));
        }
      }
    }
    return summaries;
  }
}
