import java.util.*;

/** Shared console formatting and safe input. */
public class ConsoleUI {
    static final Scanner sc = new Scanner(System.in);
    private static final int W = 60;

    static void line() { System.out.println("+" + "-".repeat(W) + "+"); }

    static void heading(String t) {
        System.out.println();
        line();
        int left = Math.max(0, (W - t.length()) / 2);
        System.out.printf("|%-" + W + "s|%n", " ".repeat(left) + t);
        line();
    }

    static void menu(String title, String... items) {
        heading(title);
        for (int i = 0; i < items.length; i++)
            System.out.printf("|  %-" + (W - 2) + "s|%n", (i + 1) + ". " + items[i]);
        line();
    }

    static void ok(String m)    { System.out.println("[SUCCESS] " + m); }
    static void error(String m) { System.out.println("[ERROR]   " + m); }
    static void warn(String m)  { System.out.println("[WARNING] " + m); }
    static void info(String m)  { System.out.println("[INFO]    " + m); }

    static String readLine(String prompt) {
        System.out.print(prompt + ": ");
        if (!sc.hasNextLine()) System.exit(0);
        return sc.nextLine().trim();
    }

    static String readText(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (!s.isEmpty()) return s;
            warn("This field cannot be empty.");
        }
    }

    static int readInt(String prompt) {
        while (true) {
            try { return Integer.parseInt(readLine(prompt)); }
            catch (NumberFormatException e) { warn("Please enter a whole number."); }
        }
    }

    static double readQuantity(String prompt) {
        while (true) {
            try {
                double d = Double.parseDouble(readLine(prompt));
                if (d > 0 && Double.isFinite(d)) return d;
            } catch (NumberFormatException e) { }
            warn("Please enter a number greater than 0.");
        }
    }

    static void table(List<String[]> rows, String... head) {
        if (rows.isEmpty()) { info("No records found."); return; }
        int[] w = new int[head.length];
        List<String[]> all = new ArrayList<>(rows);
        all.add(0, head);
        for (String[] r : all)
            for (int i = 0; i < w.length; i++)
                w[i] = Math.max(w[i], String.valueOf(r[i]).length());
        StringBuilder sep = new StringBuilder("+");
        for (int n : w) sep.append("-".repeat(n + 2)).append("+");
        System.out.println(sep);
        for (int k = 0; k < all.size(); k++) {
            StringBuilder b = new StringBuilder("|");
            for (int i = 0; i < w.length; i++)
                b.append(String.format(" %-" + w[i] + "s |", String.valueOf(all.get(k)[i])));
            System.out.println(b);
            if (k == 0) System.out.println(sep);
        }
        System.out.println(sep);
    }
}
