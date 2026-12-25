package com.citusmedia.surtidor;

import java.io.IOException;
import java.util.*;
import java.util.regex.*;

/** Lee el Excel oficial (formato .xls) sin librerías y con poca memoria. Devuelve JSON. */
final class Prices {
  private byte[] b; private int p, end;            // flujo del libro
  private int u16(int o) { return (b[o] & 255) | (b[o + 1] & 255) << 8; }
  private static int i32(byte[] a, int o) { return (a[o] & 255) | (a[o + 1] & 255) << 8 | (a[o + 2] & 255) << 16 | (a[o + 3] & 255) << 24; }

  static String json(byte[] file) throws IOException {
    try { return new Prices().read(file); }
    catch (RuntimeException e) { throw new IOException("formato " + e.getClass().getSimpleName()); }
  }

  /** Extrae el libro del contenedor OLE. */
  private static byte[] book(byte[] f) throws IOException {
    if (i32(f, 0) != 0xE011CFD0) throw new IOException("no es un xls");
    int sh = f[30], ss = 1 << sh, per = ss / 4, nf = i32(f, 44); int[] fat = new int[nf * per]; int k = 0, dif = i32(f, 68);
    for (int i = 0; i < 109 && k < nf; i++) load(f, i32(f, 76 + 4 * i), ss, fat, k++);
    while (dif >= 0 && k < nf) { int o = (dif + 1) * ss; for (int i = 0; i < per - 1 && k < nf; i++) load(f, i32(f, o + 4 * i), ss, fat, k++); dif = i32(f, o + ss - 4); }
    for (int s = i32(f, 48); s >= 0; s = fat[s])
      for (int o = (s + 1) * ss; o < (s + 2) * ss; o += 128) {
        int n = (f[o + 64] & 255) / 2 - 1; StringBuilder w = new StringBuilder(); for (int i = 0; i < n; i++) w.append((char) (f[o + 2 * i] & 255));
        if (w.toString().equals("Workbook") || w.toString().equals("Book")) {
          int len = i32(f, o + 120), at = 0; byte[] r = new byte[len];
          for (int q = i32(f, o + 116); q >= 0 && at < len; q = fat[q]) { int c = Math.min(ss, len - at); System.arraycopy(f, (q + 1) * ss, r, at, c); at += c; }
          return r;
        }
      }
    throw new IOException("sin libro");
  }
  private static void load(byte[] f, int s, int ss, int[] fat, int k) { int o = (s + 1) * ss; for (int i = 0; i < ss / 4; i++) fat[k * ss / 4 + i] = i32(f, o + 4 * i); }

  private int next() { if (p >= end) { if (u16(end) != 0x3C) throw new IllegalStateException(); p = end + 4; end = p + u16(end + 2); } return b[p++] & 255; }
  private int n16() { int a = next(); return a | next() << 8; }
  private String[] sst(int o, int l) {
    p = o + 8; end = o + l; String[] r = new String[i32(b, o + 4)]; char[] c = new char[256];
    for (int i = 0; i < r.length; i++) {
      int n = n16(), fl = next(), runs = (fl & 8) != 0 ? n16() : 0, ext = 0;
      if ((fl & 4) != 0) { ext = n16(); ext |= n16() << 16; }
      if (c.length < n) c = new char[n];
      boolean wide = (fl & 1) != 0;
      for (int j = 0; j < n; j++) { if (p >= end) wide = (next() & 1) != 0; c[j] = (char) (wide ? n16() : next()); }
      r[i] = new String(c, 0, n);
      for (int j = runs * 4 + ext; j > 0; j--) next();
    }
    return r;
  }

  private static final String[] COL = {"Rótulo", "Dirección", "Municipio", "Latitud", "Longitud", "Precio gasolina 95 E5", "Precio gasolina 98 E5", "Precio gasóleo A", "Precio gases licuados del petróleo", "Horario", "Tipo venta", "Margen", "Precio gasóleo Premium", "Precio gasolina 98 E10"};
  private String read(byte[] f) throws IOException {
    b = book(f); String[] st = new String[0]; String[] v = new String[64]; int[] ix = null; int row = -1, count = 0; String when = ""; StringBuilder out = new StringBuilder(1500000); Map<String, String> memo = new HashMap<>();
    for (int o = 0; o + 4 <= b.length; ) {
      int t = u16(o), l = u16(o + 2), d = o + 4; o = d + l;
      if (t == 0xFC) { st = sst(d, l); continue; }
      boolean lab = t == 0xFD, num = t == 0x203, rk = t == 0x27E;
      if (!lab && !num && !rk && !(t == 0x0A && row >= 0)) continue;
      int r = t == 0x0A ? -2 : u16(d);
      if (r != row) {
        if (row >= 0) {
          if (ix == null) {
            if ("Fecha:".equals(v[0])) for (int i = 1; i < 6 && when.isEmpty(); i++) if (v[i] != null) when = v[i];
            if ("Provincia".equals(v[0])) { ix = new int[COL.length]; for (int i = 0; i < COL.length; i++) { ix[i] = -1; for (int j = 0; j < v.length; j++) if (v[j] != null && v[j].trim().equals(COL[i])) { ix[i] = j; break; } if (ix[i] < 0 && i < 11) throw new IOException("falta " + COL[i]); } }
            else if (row > 20) throw new IOException("sin cabecera");
          } else if (add(out, v, ix, memo, count > 0)) count++;
        }
        Arrays.fill(v, null); row = r; if (r < 0) break;
      }
      int c = u16(d + 2); if (c >= v.length) continue;
      if (lab) v[c] = st[i32(b, d + 6)];
      else if (num) v[c] = String.valueOf(Double.longBitsToDouble((i32(b, d + 6) & 0xFFFFFFFFL) | (long) i32(b, d + 10) << 32));
      else { int q = i32(b, d + 6); double x = (q & 2) != 0 ? q >> 2 : Double.longBitsToDouble((long) (q & ~3) << 32); v[c] = String.valueOf((q & 1) != 0 ? x / 100 : x); }
    }
    if (count < 5000) throw new IOException("solo " + count + " gasolineras");
    return "{\"t\":" + q(when) + ",\"rows\":[" + out + "]}";
  }
  private static double n(String s) { if (s == null || s.isEmpty()) return 0; try { return Double.parseDouble(s.replace(',', '.')); } catch (NumberFormatException e) { return 0; } }
  private boolean add(StringBuilder o, String[] v, int[] ix, Map<String, String> m, boolean comma) {
    if (!"P".equals(v[ix[10]])) return false;
    double la = n(v[ix[3]]), lo = n(v[ix[4]]); if (la < 27 || la > 44.5 || lo < -19 || lo > 5 || lo == 0) return false;
    boolean any = false; String[] pr = new String[4]; for (int i = 0; i < 4; i++) { double x = n(v[ix[5 + i]]); boolean ok = x > .3 && x < 4; pr[i] = ok ? num(x) : "null"; any |= ok; }
    boolean e10 = false; if ("null".equals(pr[1])) { String s = opt(v, ix[13]); if (s != null) { pr[1] = s; e10 = any = true; } }
    if (!any) return false;
    String mu = v[ix[2]] == null ? "" : v[ix[2]].split("/")[0];
    if (comma) o.append(',');
    o.append('[').append(q(title(v[ix[0]], m))).append(',').append(q(title(v[ix[1]], null))).append(',').append(q(title(mu, m))).append(',').append(num(la)).append(',').append(num(lo));
    for (String s : pr) o.append(',').append(s);
    o.append(',').append(q(v[ix[9]] == null ? "" : v[ix[9]])); String mg = ix[11] < 0 ? null : v[ix[11]]; boolean lado = "D".equals(mg) || "I".equals(mg); String pm = opt(v, ix[12]);
    if (lado || pm != null || e10) o.append(",\"").append(lado ? mg : "").append('"');
    if (pm != null || e10) o.append(',').append(pm);
    if (e10) o.append(",1");
    o.append(']'); return true;
  }
  private static String num(double x) { String s = String.format(Locale.US, "%.6f", x); int e = s.length(); while (s.charAt(e - 1) == '0') e--; if (s.charAt(e - 1) == '.') e--; return s.substring(0, e); }
  private static String opt(String[] v, int i) { if (i < 0) return null; double x = n(v[i]); return x > .3 && x < 4 ? num(x) : null; }
  private static String q(String s) { StringBuilder o = new StringBuilder("\""); for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c == '"' || c == '\\') o.append('\\').append(c); else if (c < 32) o.append(' '); else o.append(c); } return o.append('"').toString(); }

  // «CALLE ESQUIROZ, 43» -> «Calle Esquíroz, 43»
  private static final Pattern SP = Pattern.compile("\\s+"), TY = Pattern.compile("^(calle|cl|carretera) (carretera|poligono)\\b", Pattern.CASE_INSENSITIVE), SN = Pattern.compile(",? ?\\bS[/.]N\\.?(, S/N)?$", Pattern.CASE_INSENSITIVE);
  private static final Set<String> LOW = new HashSet<>(Arrays.asList("de", "del", "la", "el", "los", "las", "y", "km.", "km")), UP = new HashSet<>(Arrays.asList("an", "bp", "ids", "dst", "sl", "bm", "ii", "iii", "iv"));
  private static final Map<String, String> FIX = new HashMap<>();
  static { String[] a = {"poligono", "Polígono", "autovia", "Autovía", "esquiroz", "Esquíroz", "guipuzcoa", "Guipúzcoa", "energeticos", "Energéticos", "estacion", "Estación", "gasoleos", "Gasóleos"}; for (int i = 0; i < a.length; i += 2) FIX.put(a[i], a[i + 1]); }
  static String title(String s, Map<String, String> memo) {
    if (s == null) return ""; if (memo != null && memo.containsKey(s)) return memo.get(s);
    String x = SP.matcher(s).replaceAll(" ").replace("\"", "").replace("<", "").replace(">", "").trim();
    if (x.startsWith(",")) x = x.substring(1).trim(); if (x.endsWith(",")) x = x.substring(0, x.length() - 1);
    x = SN.matcher(TY.matcher(x).replaceFirst("$2")).replaceFirst("").toLowerCase(Locale.ROOT);
    StringBuilder o = new StringBuilder(); int i = 0, n = x.length();
    while (i < n) {
      if (!Character.isLetter(x.charAt(i))) { o.append(x.charAt(i++)); continue; }
      int j = i; while (j < n && Character.isLetter(x.charAt(j))) j++;
      String w = x.substring(i, j), dot = j < n && x.charAt(j) == '.' ? w + "." : w; boolean digit = i > 0 && Character.isDigit(x.charAt(i - 1));
      if (FIX.containsKey(w)) o.append(FIX.get(w)); else if (UP.contains(w) && dot.equals(w)) o.append(w.toUpperCase(Locale.ROOT));
      else if (i > 0 && x.charAt(i - 1) == ' ' && (LOW.contains(w) || LOW.contains(dot))) o.append(w);
      else if (digit) o.append(w); else o.append(Character.toUpperCase(w.charAt(0))).append(w, 1, w.length());
      i = j;
    }
    x = o.toString(); if (memo != null) memo.put(s, x); return x;
  }

  public static void main(String[] a) throws Exception { // prueba desde consola
    java.io.RandomAccessFile r = new java.io.RandomAccessFile(a[0], "r"); byte[] f = new byte[(int) r.length()]; r.readFully(f);
    long t = System.currentTimeMillis(); String s = json(f); System.out.println((System.currentTimeMillis() - t) + " ms, " + s.length());
    if (a.length > 1) { java.io.FileOutputStream o = new java.io.FileOutputStream(a[1]); o.write(s.getBytes("UTF-8")); o.close(); }
  }
}
