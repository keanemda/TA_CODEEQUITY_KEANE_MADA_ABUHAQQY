import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Stack;
import javax.swing.*;

// ===== BLOK (Modul 5 dan 6: OOP) =====
abstract class Blok {
    private String isi;                          // encapsulation
    Blok(String isi) { this.isi = isi; }
    String getIsi() { return isi; }

    abstract String teks();                      // tulisan pada blok
    abstract String kodeJava();                  // kode Java dari blok
    abstract Color warna();
    abstract int jalankan(Program p, int i);     // hasil: nomor blok berikutnya
}

class IsiBlok extends Blok {                     // contoh: x = x + 1
    IsiBlok(String isi) { super(isi); }
    String teks() { return getIsi(); }
    String kodeJava() { return getIsi() + ";"; }
    Color warna() { return new Color(224, 98, 44); }
    int jalankan(Program p, int i) {
        String[] bagian = getIsi().split("=", 2);
        p.simpan(bagian[0].trim(), p.hitung(bagian[1]));
        return i + 1;
    }
}

class CetakBlok extends Blok {                   // contoh: x  atau  Halo
    CetakBlok(String isi) { super(isi); }
    String teks() { return "cetak " + getIsi(); }
    String kodeJava() {
        if (Program.kodeKolom.contains(getIsi())) return "System.out.println(" + getIsi() + ");";
        return "System.out.println(\"" + getIsi() + "\");";
    }
    Color warna() { return new Color(36, 124, 220); }
    int jalankan(Program p, int i) {
        if (p.cari(getIsi()) >= 0) p.output.add("" + p.ambil(getIsi()));
        else p.output.add(getIsi());
        return i + 1;
    }
}

class JikaBlok extends Blok {                    // contoh: x > 3
    JikaBlok(String isi) { super(isi); }
    String teks() { return "jika " + getIsi(); }
    String kodeJava() { return "if (" + getIsi() + ") {"; }
    Color warna() { return new Color(124, 86, 224); }
    int jalankan(Program p, int i) {
        if (p.cek(getIsi())) return i + 1;
        return p.pasangan[i] + 1;                // lompati isi blok
    }
}

class LainnyaBlok extends Blok {
    LainnyaBlok() { super(""); }
    String teks() { return "lainnya"; }
    String kodeJava() { return "} else {"; }
    Color warna() { return new Color(124, 86, 224); }
    int jalankan(Program p, int i) { return p.pasangan[i] + 1; }
}

class UlangiBlok extends Blok {                  // contoh: x < 5
    UlangiBlok(String isi) { super(isi); }
    String teks() { return "ulangi selama " + getIsi(); }
    String kodeJava() { return "while (" + getIsi() + ") {"; }
    Color warna() { return new Color(214, 54, 122); }
    int jalankan(Program p, int i) {
        if (p.cek(getIsi())) return i + 1;
        return p.pasangan[i] + 1;
    }
}

class SelesaiBlok extends Blok {
    SelesaiBlok() { super(""); }
    String teks() { return "selesai"; }
    String kodeJava() { return "}"; }
    Color warna() { return new Color(90, 95, 125); }
    int jalankan(Program p, int i) {
        int awal = p.pasangan[i];
        if (p.blok.get(awal) instanceof UlangiBlok) return awal;   // kembali ke atas
        return i + 1;
    }
}

// ===== MESIN PROGRAM =====
class Program {
    static ArrayList<String> kodeKolom = new ArrayList<>();        // nama variabel
    ArrayList<Blok> blok;
    int[] pasangan;
    String[] nama = new String[20];                                // Modul 1: array
    int[] nilai = new int[20];
    int jumlah = 0;
    Queue<String> output = new LinkedList<>();                     // Modul 7: queue

    Program(ArrayList<Blok> blok) { this.blok = blok; }

    int cari(String n) {                                           // Modul 3: perulangan
        for (int i = 0; i < jumlah; i++) {
            if (nama[i].equals(n.trim())) return i;
        }
        return -1;
    }

    void simpan(String n, int angka) {
        int i = cari(n);
        if (i < 0) {
            i = jumlah;
            nama[i] = n;
            jumlah++;
        }
        nilai[i] = angka;
    }

    int ambil(String kata) {                     // kata bisa angka atau variabel
        int i = cari(kata);
        if (i >= 0) return nilai[i];
        return Integer.parseInt(kata.trim());
    }

    int hitung(String rumus) {                   // "5"  atau  "x + 1"
        String[] k = rumus.trim().split(" ");
        if (k.length == 1) return ambil(k[0]);
        int a = ambil(k[0]);
        int b = ambil(k[2]);
        switch (k[1]) {                          // Modul 2: percabangan
            case "+": return a + b;
            case "-": return a - b;
            case "*": return a * b;
            case "/": return a / b;
            case "%": return a % b;
            default: throw new IllegalArgumentException();
        }
    }

    boolean cek(String kondisi) {                // "x < 5"
        String[] k = kondisi.trim().split(" ");
        int a = ambil(k[0]);
        int b = ambil(k[2]);
        switch (k[1]) {
            case "<": return a < b;
            case ">": return a > b;
            case "<=": return a <= b;
            case ">=": return a >= b;
            case "==": return a == b;
            case "!=": return a != b;
            default: throw new IllegalArgumentException();
        }
    }

    // mencocokkan jika/ulangi dengan selesai memakai Stack (Modul 7)
    boolean cariPasangan() {
        pasangan = new int[blok.size()];
        Stack<Integer> tumpukan = new Stack<>();
        for (int i = 0; i < blok.size(); i++) {
            Blok b = blok.get(i);
            if (b instanceof JikaBlok || b instanceof UlangiBlok) {
                tumpukan.push(i);
            } else if (b instanceof LainnyaBlok) {
                if (tumpukan.isEmpty() || !(blok.get(tumpukan.peek()) instanceof JikaBlok)) return false;
                pasangan[tumpukan.pop()] = i;
                tumpukan.push(i);
            } else if (b instanceof SelesaiBlok) {
                if (tumpukan.isEmpty()) return false;
                int awal = tumpukan.pop();
                pasangan[awal] = i;
                pasangan[i] = awal;
            }
        }
        return tumpukan.isEmpty();
    }

    String jalankan() {
        if (!cariPasangan()) return "Cek blok jika, lainnya, ulangi, dan selesai.";
        String pesan = "Selesai.";
        int i = 0;
        int langkah = 0;
        try {
            while (i < blok.size() && langkah < 1000) {
                i = blok.get(i).jalankan(this, i);
                langkah++;
            }
            if (i < blok.size()) pesan = "Dihentikan: perulangan terlalu lama.";
        } catch (RuntimeException e) {
            pesan = "Salah pada blok: " + blok.get(i).teks();
        }
        String hasil = "";
        while (!output.isEmpty()) hasil += output.poll() + "\n";
        return hasil + pesan;
    }
}

// ===== KOMPONEN BERSUDUT BULAT =====
class TombolBulat extends JButton {
    TombolBulat(String teks, Color warna) {
        super(teks);
        setBackground(warna);
        setForeground(Color.WHITE);
        setFont(new Font("Segoe UI", Font.BOLD, 14));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        setContentAreaFilled(false);             // latar digambar sendiri
        setFocusPainted(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
    }
    protected void paintComponent(Graphics g) {
        g.setColor(getBackground());
        g.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
        super.paintComponent(g);                 // gambar tulisan
    }
}

// ===== TAMPILAN (Modul 8: GUI) =====
public class CodeEquity extends JFrame {
    static final Color GELAP = new Color(15, 17, 28);
    static final Color PANEL = new Color(26, 29, 45);

    ArrayList<Blok> blok = new ArrayList<>();
    Stack<ArrayList<Blok>> riwayat = new Stack<>();                // untuk Undo
    DefaultListModel<Blok> model = new DefaultListModel<>();
    JList<Blok> daftar = new JList<>(model);
    JTextArea kode = new JTextArea();
    JTextArea hasil = new JTextArea();
    String[] lencana = {"Langkah Pertama", "Pengambil Keputusan", "Ahli Perulangan"};
    boolean[] didapat = new boolean[3];
    JLabel poin = new JLabel("Poin: 0   ");

    CodeEquity() {
        super("CodeEquity");
        getContentPane().setBackground(GELAP);
        setLayout(new BorderLayout(8, 8));

        JPanel kepala = new JPanel(new BorderLayout());
        kepala.setBackground(GELAP);
        kepala.setBorder(BorderFactory.createEmptyBorder(12, 16, 4, 12));
        JLabel judul = new JLabel("CodeEquity");
        judul.setForeground(new Color(52, 224, 161));
        judul.setFont(new Font("Segoe UI", Font.BOLD, 26));
        kepala.add(judul, BorderLayout.WEST);
        JPanel atas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        atas.setBackground(GELAP);
        poin.setForeground(Color.YELLOW);
        poin.setFont(new Font("Segoe UI", Font.BOLD, 14));
        atas.add(poin);
        kepala.add(atas, BorderLayout.EAST);
        String[] menu = {"Jalankan", "Undo", "Hapus", "Baru", "Lencana"};
        for (String m : menu) {
            Color warna = new Color(48, 53, 80);
            if (m.equals("Jalankan")) warna = new Color(22, 163, 110);
            JButton t = tombol(m, warna);
            t.addActionListener(e -> aksi(m));
            atas.add(t);
        }
        add(kepala, BorderLayout.NORTH);

        JPanel kiri = new JPanel(new GridLayout(0, 1, 0, 10));
        kiri.setBackground(PANEL);
        kiri.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JLabel petunjuk = new JLabel("Seret blok ke tengah");
        petunjuk.setForeground(Color.LIGHT_GRAY);
        kiri.add(petunjuk);
        String[] jenis = {"isi", "cetak", "jika", "lainnya", "ulangi", "selesai"};
        for (String j : jenis) kiri.add(tombolBlok(j));
        JPanel bungkus = new JPanel(new BorderLayout());   // agar tombol tidak terlalu tinggi
        bungkus.setBackground(PANEL);
        bungkus.add(kiri, BorderLayout.NORTH);
        add(bungkus, BorderLayout.WEST);

        daftar.setBackground(PANEL);
        daftar.setCellRenderer(new TampilanBlok());
        pasangMouse();
        add(kotak(daftar, "Area kerja (klik 2x untuk ubah)"), BorderLayout.CENTER);

        JPanel kanan = new JPanel(new GridLayout(2, 1, 0, 8));
        kanan.setBackground(GELAP);
        kanan.setPreferredSize(new Dimension(330, 0));
        aturTeks(kode, new Color(180, 200, 255));
        aturTeks(hasil, new Color(52, 224, 161));
        kanan.add(kotak(kode, "Kode Java"));
        kanan.add(kotak(hasil, "Hasil"));
        add(kanan, BorderLayout.EAST);

        setSize(1150, 680);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    JButton tombol(String teks, Color warna) {
        return new TombolBulat(teks, warna);
    }

    JScrollPane kotak(JComponent isi, String judul) {
        JScrollPane s = new JScrollPane(isi);
        s.setBackground(PANEL);
        s.getViewport().setBackground(PANEL);
        s.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(6, 8, 8, 8),
                judul, 0, 0, new Font("Segoe UI", Font.BOLD, 13), Color.LIGHT_GRAY));
        return s;
    }

    void aturTeks(JTextArea area, Color warna) {
        area.setEditable(false);
        area.setBackground(GELAP);
        area.setForeground(warna);
        area.setMargin(new Insets(10, 10, 10, 10));
        area.setFont(new Font("Consolas", Font.PLAIN, 14));
    }

    Blok buatBlok(String jenis, String isi) {
        switch (jenis) {
            case "isi": return new IsiBlok(isi);
            case "cetak": return new CetakBlok(isi);
            case "jika": return new JikaBlok(isi);
            case "lainnya": return new LainnyaBlok();
            case "ulangi": return new UlangiBlok(isi);
            default: return new SelesaiBlok();
        }
    }

    Blok blokBaru(String jenis) {
        String contoh = "";
        if (jenis.equals("isi")) contoh = "x = 0";
        if (jenis.equals("cetak")) contoh = "x";
        if (jenis.equals("jika")) contoh = "x > 3";
        if (jenis.equals("ulangi")) contoh = "x < 5";
        return buatBlok(jenis, contoh);
    }

    // drag and drop dari panel kiri ke area kerja
    JButton tombolBlok(String jenis) {
        JButton t = tombol(jenis, blokBaru(jenis).warna());
        t.addMouseListener(new MouseAdapter() {
            public void mouseReleased(MouseEvent e) {
                Point p = SwingUtilities.convertPoint(t, e.getPoint(), daftar);
                if (daftar.getVisibleRect().contains(p)) tambah(posisi(p), blokBaru(jenis));
                else if (t.contains(e.getPoint())) tambah(blok.size(), blokBaru(jenis));
            }
        });
        return t;
    }

    // drag untuk memindah blok, klik dua kali untuk mengubah
    void pasangMouse() {
        daftar.addMouseListener(new MouseAdapter() {
            int asal = -1;
            public void mousePressed(MouseEvent e) {
                asal = daftar.locationToIndex(e.getPoint());
            }
            public void mouseReleased(MouseEvent e) {
                if (asal < 0) return;
                int tujuan = daftar.locationToIndex(e.getPoint());
                if (daftar.contains(e.getPoint()) && tujuan != asal) pindah(asal, tujuan);
                else if (e.getClickCount() == 2) ubah(asal);
            }
        });
    }

    int posisi(Point p) {                       // posisi sisip sesuai letak mouse
        int i = daftar.locationToIndex(p);
        if (i < 0) return 0;
        Rectangle r = daftar.getCellBounds(i, i);
        if (p.y > r.y + r.height / 2) return i + 1;
        return i;
    }

    void ingat() { riwayat.push(new ArrayList<>(blok)); }

    void tambah(int i, Blok b) {
        ingat();
        blok.add(i, b);
        perbarui();
    }

    void pindah(int asal, int tujuan) {
        ingat();
        Blok b = blok.remove(asal);
        blok.add(tujuan, b);
        perbarui();
    }

    void ubah(int i) {
        Blok lama = blok.get(i);
        if (lama.getIsi().isEmpty()) return;
        String isi = JOptionPane.showInputDialog(this, "Isi blok (beri spasi, contoh: x = x + 1)", lama.getIsi());
        if (isi == null || isi.trim().isEmpty()) return;
        if (lama instanceof IsiBlok && !isi.contains("=")) return;
        String jenis = "ulangi";
        if (lama instanceof IsiBlok) jenis = "isi";
        if (lama instanceof CetakBlok) jenis = "cetak";
        if (lama instanceof JikaBlok) jenis = "jika";
        ingat();
        blok.set(i, buatBlok(jenis, isi.trim()));
        perbarui();
    }

    void perbarui() {                           // gambar ulang daftar dan kode Java
        model.clear();
        Program.kodeKolom.clear();
        String teks = "";
        for (Blok b : blok) {
            if (b instanceof IsiBlok) {
                String n = b.getIsi().split("=")[0].trim();
                if (!Program.kodeKolom.contains(n)) Program.kodeKolom.add(n);
            }
        }
        for (String n : Program.kodeKolom) teks += "int " + n + " = 0;\n";
        for (Blok b : blok) {
            model.addElement(b);
            teks += b.kodeJava() + "\n";
        }
        kode.setText(teks);
    }

    void aksi(String menu) {
        if (menu.equals("Jalankan")) {
            Program p = new Program(blok);
            String keluaran = p.jalankan();
            hasil.setText(keluaran);
            if (keluaran.endsWith("Selesai.") && !blok.isEmpty()) beriLencana();
        } else if (menu.equals("Undo") && !riwayat.isEmpty()) {
            blok = riwayat.pop();
            perbarui();
        } else if (menu.equals("Hapus") && daftar.getSelectedIndex() >= 0) {
            int i = daftar.getSelectedIndex();
            ingat();
            blok.remove(i);
            perbarui();
        } else if (menu.equals("Baru")) {
            ingat();
            blok.clear();
            perbarui();
        } else if (menu.equals("Lencana")) {
            String teks = "";
            for (int i = 0; i < lencana.length; i++) {
                teks += lencana[i] + (didapat[i] ? " : sudah didapat\n" : " : terkunci\n");
            }
            JOptionPane.showMessageDialog(this, teks);
        }
    }

    void beriLencana() {
        boolean[] syarat = {true, false, false};
        for (Blok b : blok) {
            if (b instanceof JikaBlok) syarat[1] = true;
            if (b instanceof UlangiBlok) syarat[2] = true;
        }
        int total = 0;
        for (int i = 0; i < lencana.length; i++) {
            if (syarat[i] && !didapat[i]) {
                didapat[i] = true;
                JOptionPane.showMessageDialog(this, "Lencana baru: " + lencana[i]);
            }
            if (didapat[i]) total += 10;
        }
        poin.setText("Poin: " + total + "   ");
    }

    // mengatur bentuk tiap blok di area kerja
    class TampilanBlok extends DefaultListCellRenderer {
        int geser;                               // jarak menjorok
        Color warna;
        boolean pilih;

        public Component getListCellRendererComponent(JList<?> l, Object o, int i, boolean dipilih, boolean fokus) {
            super.getListCellRendererComponent(l, o, i, dipilih, fokus);
            Blok b = (Blok) o;
            int tingkat = 0;
            for (int k = 0; k < i; k++) {
                if (blok.get(k) instanceof JikaBlok || blok.get(k) instanceof UlangiBlok) tingkat++;
                if (blok.get(k) instanceof SelesaiBlok) tingkat--;
            }
            if (b instanceof LainnyaBlok || b instanceof SelesaiBlok) tingkat--;
            geser = 10 + Math.max(0, tingkat) * 32;
            warna = b.warna();
            pilih = dipilih;
            setText(b.teks());
            setOpaque(false);
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 15));
            setBorder(BorderFactory.createEmptyBorder(13, geser + 16, 13, 10));
            return this;
        }

        protected void paintComponent(Graphics g) {
            if (pilih) {                         // garis putih saat dipilih
                g.setColor(Color.WHITE);
                g.fillRoundRect(geser - 2, 2, 304, getHeight() - 4, 22, 22);
            }
            g.setColor(warna);
            g.fillRoundRect(geser, 4, 300, getHeight() - 8, 18, 18);
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        new CodeEquity().setVisible(true);
    }
}