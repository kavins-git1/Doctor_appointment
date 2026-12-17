package app.util;

import app.exception.Problem;
import java.util.Map;

public final class Validation {

  private Validation() {}

  public static void check(boolean ok, String msg) {
    if (!ok) throw new Problem(msg);
  }

  public static String field(Map<String, String> m, String k) {
    String s = m.getOrDefault(k, "").trim();
    check(!s.isBlank(), "Missing " + k);
    return s;
  }

  public static int number(Map<String, String> m, String k, int min, int max) {
    int n = Integer.parseInt(field(m, k));
    check(n >= min && n <= max, "Invalid " + k);
    return n;
  }
}
