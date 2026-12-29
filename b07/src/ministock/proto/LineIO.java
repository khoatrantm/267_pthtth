package ministock.proto;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;

/** Đọc/ghi từng dòng trên luồng TCP, có giới hạn độ dài để server không bị tràn bộ nhớ. */
public final class LineIO {
    private LineIO() {}

    public static class LineTooLongException extends IOException {
        private static final long serialVersionUID = 1L;
        public LineTooLongException(int max) { super("Dòng dài hơn " + max + " ký tự"); }
    }

    // >>> readLine
    /** @return dòng đã bỏ ký tự xuống dòng; null nếu đối phương đã đóng kết nối. */
    public static String readLine(BufferedReader in, int max) throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') {
                int n = sb.length();
                if (n > 0 && sb.charAt(n - 1) == '\r') sb.setLength(n - 1);
                return sb.toString();
            }
            if (sb.length() >= max) throw new LineTooLongException(max);
            sb.append((char) c);
        }
        return sb.length() == 0 ? null : sb.toString();
    }
    // <<<

    /** Luôn kết thúc bằng '\n' (không dùng println vì phụ thuộc hệ điều hành). */
    public static void writeLine(Writer out, String s) throws IOException {
        out.write(s);
        out.write('\n');
    }
}
