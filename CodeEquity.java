import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Stack;
import javax.swing.*;

// ===== BLOK (Modul 5 dan 6: OOP) =====
// 'abstract' = cetakan kosong. Tidak dipakai langsung, hanya diwarisi oleh blok-blok lain.
abstract class Blok {
    // private = isi blok disimpan rapat. Orang luar harus lewat getIsi() (namanya encapsulation).
    private String isi;                          // encapsulation
    Blok(String isi) { this.isi = isi; }
    String getIsi() { return isi; }

    // 4 hal ini WAJIB dimiliki setiap blok. Isinya beda-beda untuk tiap jenis blok.
    abstract String teks();                      // tulisan pada blok
    abstract String kodeJava();                  // kode Java dari blok
    abstract Color warna();
    abstract int jalankan(Program p, int i);     // hasil: nomor blok berikutnya
}

// Blok untuk menyimpan angka ke variabel.
class IsiBlok extends Blok {                     // contoh: x = x + 1
    IsiBlok(String isi) { super(isi); }
    String teks() { return getIsi(); }
    String kodeJava() { return getIsi() + ";"; }
    Color warna() { return new Color(224, 98, 44); }
    int jalankan(Program p, int i) {
        // Pecah tulisan di tanda '=': kiri = nama variabel, kanan = rumusnya.
        String[] bagian = getIsi().split("=", 2);
        // Hitung rumusnya, lalu simpan hasilnya ke variabel.
        p.simpan(bagian[0].trim(), p.hitung(bagian[1]));
        // 'i + 1' artinya: setelah ini lanjut ke blok di bawahnya.
        return i + 1;
    }
}

// Blok untuk menampilkan tulisan atau isi variabel.
class CetakBlok extends Blok {                   // contoh: x  atau  Halo
    CetakBlok(String isi) { super(isi); }
    String teks() { return "cetak " + getIsi(); }
    String kodeJava() {
        // Kalau isinya nama variabel, di kode Java tanpa tanda kutip. Kalau tulisan biasa, pakai kutip.
        if (Program.kodeKolom.contains(getIsi())) return "System.out.println(" + getIsi() + ");";
        return "System.out.println(\"" + getIsi() + "\");";
    }
    Color warna() { return new Color(36, 124, 220); }
    int jalankan(Program p, int i) {
        // Kalau isinya nama variabel, tampilkan angkanya. Kalau bukan, tampilkan tulisannya.
        if (p.cari(getIsi()) >= 0) p.output.add("" + p.ambil(getIsi()));
        else p.output.add(getIsi());
        return i + 1;
    }
}

// Blok 'jika': kondisi benar -> masuk ke dalam. Salah -> lompat ke setelah 'selesai'.
class JikaBlok extends Blok {                    // contoh: x > 3
    JikaBlok(String isi) { super(isi); }
    String teks() { return "jika " + getIsi(); }
    String kodeJava() { return "if (" + getIsi() + ") {"; }
    Color warna() { return new Color(124, 86, 224); }
    int jalankan(Program p, int i) {
        // Kondisi benar -> lanjut ke blok berikutnya (masuk ke dalam).
        if (p.cek(getIsi())) return i + 1;
        // UBAH 1: kalau pasangannya "lainnya jika", cek kondisinya dulu
        Blok lain = p.blok.get(p.pasangan[i]);
        if (lain instanceof LainnyaBlok && !lain.getIsi().isEmpty() && !p.cek(lain.getIsi()))
            return p.pasangan[p.pasangan[i]] + 1;   // kondisinya juga salah -> lompat sampai setelah 'selesai'
        return p.pasangan[i] + 1;                // lompati isi blok
    }
}

// Blok 'lainnya' (else): dijalankan kalau 'jika' di atasnya salah.
class LainnyaBlok extends Blok {
    LainnyaBlok(String isi) { super(isi); }      // UBAH 1: sekarang boleh punya isi (kondisi)
    String teks() { return getIsi().isEmpty() ? "lainnya" : "lainnya jika " + getIsi(); }   // UBAH 1
    String kodeJava() { return getIsi().isEmpty() ? "} else {" : "} else if (" + getIsi() + ") {"; }   // UBAH 1
    Color warna() { return new Color(124, 86, 224); }
    // Kalau sampai sini, artinya 'jika' tadi benar. Jadi bagian lainnya dilompati.
    int jalankan(Program p, int i) { return p.pasangan[i] + 1; }
}

// Blok 'ulangi' (while): mengulang isinya selama kondisi masih benar.
class UlangiBlok extends Blok {                  // contoh: x < 5
    UlangiBlok(String isi) { super(isi); }
    String teks() { return "ulangi selama " + getIsi(); }
    String kodeJava() { return "while (" + getIsi() + ") {"; }
    Color warna() { return new Color(214, 54, 122); }
    int jalankan(Program p, int i) {
        // Kondisi benar -> kerjakan isinya. Salah -> keluar dari perulangan.
        if (p.cek(getIsi())) return i + 1;
        return p.pasangan[i] + 1;
    }
}

// Blok 'selesai' = tanda tutup untuk 'jika' dan 'ulangi'.
class SelesaiBlok extends Blok {
    SelesaiBlok() { super(""); }
    String teks() { return "selesai"; }
    String kodeJava() { return "}"; }
    Color warna() { return new Color(90, 95, 125); }
    int jalankan(Program p, int i) {
        // 'awal' = nomor blok pembuka yang berpasangan dengan 'selesai' ini.
        int awal = p.pasangan[i];
        if (p.blok.get(awal) instanceof UlangiBlok) return awal;   // kembali ke atas
        return i + 1;
    }
}

// ===== MESIN PROGRAM =====
// 'Program' = mesin yang menjalankan blok satu per satu.
class Program {
    static ArrayList<String> kodeKolom = new ArrayList<>();        // nama variabel
    ArrayList<Blok> blok;
    // pasangan[i] = nomor blok pasangannya (jika/ulangi <-> selesai).
    int[] pasangan;
    String[] nama = new String[20];                                // Modul 1: array
    // nama[3] dan nilai[3] itu sepasang: nama variabel dan angkanya disimpan di nomor yang sama.
    int[] nilai = new int[20];
    int jumlah = 0;
    Queue<String> output = new LinkedList<>();                     // Modul 7: queue

    Program(ArrayList<Blok> blok) { this.blok = blok; }

    // Cari nama variabel di daftar nama. Ketemu -> kasih nomornya. Tidak ketemu -> -1.
    int cari(String n) {                                           // Modul 3: perulangan
        for (int i = 0; i < jumlah; i++) {
            if (nama[i].equals(n.trim())) return i;
        }
        return -1;
    }

    // Simpan angka ke variabel. Kalau variabelnya belum ada, dibuat dulu.
    void simpan(String n, int angka) {
        int i = cari(n);
        if (i < 0) {
            i = jumlah;
            nama[i] = n;
            jumlah++;
        }
        nilai[i] = angka;
    }

    // Ambil angka: kalau itu nama variabel, ambil nilainya. Kalau bukan, berarti sudah angka biasa.
    int ambil(String kata) {                     // kata bisa angka atau variabel
        int i = cari(kata);
        if (i >= 0) return nilai[i];
        return Integer.parseInt(kata.trim());
    }

    // Hitung rumus seperti 'x + 1'. Dipecah jadi 3 potongan: x, +, 1.
    int hitung(String rumus) {                   // "5"  atau  "x + 1"
        String[] k = rumus.trim().split(" ");
        // Cuma 1 potongan (misal '5') -> tidak perlu dihitung.
        if (k.length == 1) return ambil(k[0]);
        int a = ambil(k[0]);
        int b = ambil(k[2]);
        // Lihat tanda operatornya, lalu hitung sesuai tandanya.
        switch (k[1]) {                          // Modul 2: percabangan
            case "+": return Math.addExact(a, b);        // UBAH 2: error kalau hasil kebesaran
            case "-": return Math.subtractExact(a, b);   // UBAH 2
            case "*": return Math.multiplyExact(a, b);   // UBAH 2
            case "/": return a / b;
            case "%": return a % b;
            default: throw new IllegalArgumentException();
        }
    }

    // Cek kondisi seperti 'x < 5'. Hasilnya benar (true) atau salah (false).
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
        // Tumpukan = seperti tumpukan piring: yang terakhir ditaruh, itu yang pertama diambil.
        Stack<Integer> tumpukan = new Stack<>();
        for (int i = 0; i < blok.size(); i++) {
            Blok b = blok.get(i);
            if (b instanceof JikaBlok || b instanceof UlangiBlok) {
                // Ketemu pembuka (jika/ulangi) -> taruh nomornya di tumpukan.
                tumpukan.push(i);
            } else if (b instanceof LainnyaBlok) {
                // 'lainnya' harus punya 'jika' di atasnya. Kalau tidak, susunan blok salah.
                if (tumpukan.isEmpty() || !(blok.get(tumpukan.peek()) instanceof JikaBlok)) return false;
                pasangan[tumpukan.pop()] = i;
                tumpukan.push(i);
            } else if (b instanceof SelesaiBlok) {
                // Ketemu 'selesai' tapi tidak ada pembuka -> susunan salah.
                if (tumpukan.isEmpty()) return false;
                // Ambil pembuka yang terakhir, itu pasangan 'selesai' ini.
                int awal = tumpukan.pop();
                // Catat pasangannya dua arah (pembuka <-> selesai).
                pasangan[awal] = i;
                pasangan[i] = awal;
            }
        }
        // Di akhir tumpukan harus kosong. Kalau tidak, ada pembuka yang belum ditutup.
        return tumpukan.isEmpty();
    }

    // Ini yang dipanggil saat tombol Jalankan diklik.
    String jalankan() {
        // Cek dulu susunan blok-nya benar atau tidak.
        if (!cariPasangan()) return "Cek blok jika, lainnya, ulangi, dan selesai.";
        String pesan = "Selesai.";
        // i = nomor blok yang sedang dijalankan.
        int i = 0;
        // langkah = hitungan, supaya perulangan tidak jalan selamanya.
        int langkah = 0;
        try {
            // Terus jalankan blok selama masih ada blok dan belum 1000 langkah.
            while (i < blok.size() && langkah < 1000) {
                // Tiap blok memberi tahu nomor blok berikutnya.
                i = blok.get(i).jalankan(this, i);
                langkah++;
            }
            if (i < blok.size()) pesan = "Dihentikan: perulangan terlalu lama.";
        } catch (RuntimeException e) {
            // Kalau ada error (misal rumus salah tulis), kasih tahu blok yang salah.
            // UBAH 2: pesan dibedakan menurut jenis kesalahannya
            String di = "Salah pada blok '" + blok.get(i).teks() + "': ";
            if (e instanceof ArithmeticException) pesan = di + "tidak bisa dibagi 0, atau hasilnya terlalu besar.";
            else if (e instanceof NumberFormatException) pesan = di + "ada variabel yang belum dibuat, atau isinya bukan angka bulat.";
            else if (e instanceof ArrayIndexOutOfBoundsException) pesan = di + "rumus kurang lengkap, atau variabel lebih dari 20.";
            else if (e instanceof IllegalArgumentException) pesan = di + "tanda operatornya tidak dikenal.";
            else pesan = di + "terjadi kesalahan (" + e.getMessage() + ").";
        }
        // Ambil hasil cetak dari antrean (queue): yang masuk duluan, keluar duluan.
        String hasil = "";
        while (!output.isEmpty()) hasil += output.poll() + "\n";
        return hasil + pesan;
    }
}

// ===== KOMPONEN BERSUDUT BULAT =====
// Tombol buatan sendiri supaya sudutnya bulat (turunan dari JButton).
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
// Jendela utama aplikasi (turunan JFrame = jendela).
public class CodeEquity extends JFrame {
    static final Color GELAP = new Color(15, 17, 28);
    static final Color PANEL = new Color(26, 29, 45);

    ArrayList<Blok> blok = new ArrayList<>();
    Stack<ArrayList<Blok>> riwayat = new Stack<>();                // untuk Undo
    DefaultListModel<Blok> model = new DefaultListModel<>();
    JList<Blok> daftar = new JList<>(model);
    JTextArea kode = new JTextArea();
    JTextArea hasil = new JTextArea();
    // Nama lencana, dan penanda sudah didapat atau belum.
    String[] lencana = {"Langkah Pertama", "Pengambil Keputusan", "Ahli Perulangan"};
    boolean[] didapat = new boolean[3];
    JLabel poin = new JLabel("Poin: 0   ");

    // Bagian ini membangun tampilan. Dijalankan sekali saat aplikasi dibuka.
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
        // Tombol-tombol atas dibuat pakai perulangan, jadi tidak perlu ditulis satu-satu.
        String[] menu = {"Jalankan", "Undo", "Hapus", "Baru", "Lencana"};
        for (String m : menu) {
            Color warna = new Color(48, 53, 80);
            if (m.equals("Jalankan")) warna = new Color(22, 163, 110);
            JButton t = tombol(m, warna);
            // Kalau tombol diklik, panggil aksi() dengan nama tombolnya.
            t.addActionListener(e -> aksi(m));
            atas.add(t);
        }
        add(kepala, BorderLayout.NORTH);

        // Panel kiri: tombol jenis blok yang bisa diseret.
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
            case "lainnya": return new LainnyaBlok(isi);   // UBAH 1: isi ikut dikirim
            case "ulangi": return new UlangiBlok(isi);
            default: return new SelesaiBlok();
        }
    }

    // Blok baru diberi isi contoh supaya pengguna tahu cara menulisnya.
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
                // Ubah posisi mouse jadi posisi di area tengah.
                Point p = SwingUtilities.convertPoint(t, e.getPoint(), daftar);
                // Dilepas di area tengah -> sisipkan blok di posisi itu.
                if (daftar.getVisibleRect().contains(p)) tambah(posisi(p), blokBaru(jenis));
                // Cuma diklik di tombol -> taruh blok di paling bawah.
                else if (t.contains(e.getPoint())) tambah(blok.size(), blokBaru(jenis));
            }
        });
        return t;
    }

    // drag untuk memindah blok, klik dua kali untuk mengubah
    void pasangMouse() {
        daftar.addMouseListener(new MouseAdapter() {
            // asal = nomor blok tempat mouse ditekan.
            int asal = -1;
            public void mousePressed(MouseEvent e) {
                asal = daftar.locationToIndex(e.getPoint());
                // UBAH 2: klik di area kosong (bawah blok terakhir) bukan klik pada blok
                Rectangle r = asal < 0 ? null : daftar.getCellBounds(asal, asal);
                if (r == null || !r.contains(e.getPoint())) asal = -1;
            }
            public void mouseReleased(MouseEvent e) {
                if (asal < 0) return;
                int tujuan = daftar.locationToIndex(e.getPoint());
                // Dilepas di blok lain -> pindahkan blok. Klik 2x -> ubah isi blok.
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

    // Simpan salinan daftar blok ke tumpukan, supaya bisa di-Undo.
    void ingat() { riwayat.push(new ArrayList<>(blok)); }

    void tambah(int i, Blok b) {
        ingat();
        blok.add(i, b);
        perbarui();
    }

    // Memindah blok: ambil dari tempat lama, taruh di tempat baru.
    void pindah(int asal, int tujuan) {
        ingat();
        Blok b = blok.remove(asal);
        blok.add(tujuan, b);
        perbarui();
    }

    // Mengubah isi blok (klik 2x) lewat kotak isian.
    void ubah(int i) {
        Blok lama = blok.get(i);
        if (lama instanceof SelesaiBlok) return;   // UBAH 1: "lainnya" boleh diubah, hanya "selesai" yang tidak
        // UBAH 1: pertanyaan untuk "lainnya" berbeda
        String tanya = lama instanceof LainnyaBlok ? "Kondisi, contoh: x > 5 (kosongkan = lainnya biasa)"
                                                    : "Isi blok (beri spasi, contoh: x = x + 1)";
        String isi = JOptionPane.showInputDialog(this, tanya, lama.getIsi());
        if (isi == null) return;                                   // dibatalkan
        isi = isi.trim().replaceAll("\\s+", " ");                   // UBAH 2: spasi ganda dirapikan
        if (isi.isEmpty() && !(lama instanceof LainnyaBlok)) {     // UBAH 2: "lainnya" boleh kosong
            pesan("Isi blok tidak boleh kosong.");
            return;
        }
        String salah = periksa(lama, isi);                         // UBAH 2: periksa isi sebelum disimpan
        if (salah != null) {
            pesan(salah);
            return;
        }
        // Cari tahu jenis blok yang lama, lalu buat blok baru dengan isi yang baru.
        String jenis = "ulangi";
        if (lama instanceof IsiBlok) jenis = "isi";
        if (lama instanceof CetakBlok) jenis = "cetak";
        if (lama instanceof JikaBlok) jenis = "jika";
        if (lama instanceof LainnyaBlok) jenis = "lainnya";   // UBAH 1: dulu salah jadi "ulangi"
        ingat();
        blok.set(i, buatBlok(jenis, isi.trim()));
        perbarui();
    }

    // UBAH 2: tampilkan pesan kesalahan
    void pesan(String teks) {
        JOptionPane.showMessageDialog(this, teks, "Periksa lagi", JOptionPane.WARNING_MESSAGE);
    }

    // UBAH 2: periksa isi blok. Hasilnya pesan salah, atau null kalau isinya sudah benar
    String periksa(Blok lama, String isi) {
        if (lama instanceof CetakBlok) return null;                // tulisan apa saja boleh
        if (lama instanceof IsiBlok) {
            String[] bagian = isi.split("=", 2);
            if (bagian.length < 2) return "Harus ada tanda '=' (contoh: x = x + 1).";
            if (!bagian[0].trim().matches("[A-Za-z_][A-Za-z0-9_]*"))
                return "Nama variabel hanya huruf, angka, dan _ (tidak boleh diawali angka).";
            return periksaRumus(bagian[1].trim(), false);
        }
        if (lama instanceof LainnyaBlok && isi.isEmpty()) return null;   // lainnya biasa
        return periksaRumus(isi, true);                            // jika, lainnya jika, ulangi
    }

    // UBAH 2: rumus "x + 1" atau kondisi "x < 5" harus berbentuk: angka/variabel, operator, angka/variabel
    String periksaRumus(String rumus, boolean kondisi) {
        String[] k = rumus.split(" ");
        if (k.length == 1 && !kondisi) return operanBenar(k[0]) ? null : "'" + k[0] + "' bukan angka atau nama variabel.";
        if (k.length != 3) return "Tulis 3 bagian dipisah spasi, contoh: " + (kondisi ? "x < 5" : "x + 1") + ".";
        String operator = kondisi ? " < > <= >= == != " : " + - * / % ";
        if (!operator.contains(" " + k[1] + " ")) return "Operator '" + k[1] + "' tidak dikenal. Pilih: " + operator.trim() + ".";
        if (!operanBenar(k[0])) return "'" + k[0] + "' bukan angka atau nama variabel.";
        if (!operanBenar(k[2])) return "'" + k[2] + "' bukan angka atau nama variabel.";
        return null;
    }

    boolean operanBenar(String s) {
        return s.matches("-?\\d{1,9}") || s.matches("[A-Za-z_][A-Za-z0-9_]*");
    }

    void perbarui() {                           // gambar ulang daftar dan kode Java
        model.clear();
        Program.kodeKolom.clear();
        String teks = "";
        // Kumpulkan nama variabel dari blok 'isi' untuk ditulis 'int x = 0;' di kode Java.
        for (Blok b : blok) {
            if (b instanceof IsiBlok) {
                String n = b.getIsi().split("=")[0].trim();
                if (!Program.kodeKolom.contains(n)) Program.kodeKolom.add(n);
            }
        }
        // Tulis dulu daftar variabelnya, lalu kode tiap blok.
        for (String n : Program.kodeKolom) teks += "int " + n + " = 0;\n";
        for (Blok b : blok) {
            model.addElement(b);
            teks += b.kodeJava() + "\n";
        }
        kode.setText(teks);
    }

    // Dipanggil saat tombol atas diklik. Cek namanya, lalu kerjakan.
    void aksi(String menu) {
        if (menu.equals("Jalankan")) {
            // Jalankan: buat mesin Program, jalankan, tampilkan hasilnya.
            Program p = new Program(blok);
            String keluaran = p.jalankan();
            hasil.setText(keluaran);
            // Berhasil dan ada blok -> cek apakah dapat lencana.
            if (keluaran.endsWith("Selesai.") && !blok.isEmpty()) beriLencana();
        } else if (menu.equals("Undo") && riwayat.isEmpty()) {
            pesan("Belum ada yang bisa di-Undo.");                 // UBAH 3: kasih tahu, jangan diam saja
        } else if (menu.equals("Undo")) {
            // Undo: ambil daftar blok terakhir yang disimpan.
            blok = riwayat.pop();
            perbarui();
        } else if (menu.equals("Hapus") && daftar.getSelectedIndex() >= 0) {
            int i = daftar.getSelectedIndex();
            ingat();
            blok.remove(i);
            perbarui();
        } else if (menu.equals("Baru") && !blok.isEmpty()) {   // UBAH 3: kalau sudah kosong, tidak perlu menyimpan riwayat
            riwayat.clear();
            blok = new ArrayList<>();
            hasil.setText("");
            perbarui();
        } else if (menu.equals("Lencana")) {
            String teks = "";
            for (int i = 0; i < lencana.length; i++) {
                teks += lencana[i] + (didapat[i] ? " : sudah didapat\n" : " : terkunci\n");
            }
            JOptionPane.showMessageDialog(this, teks);
        }
    }

    // Memberi lencana kalau syaratnya terpenuhi.
    void beriLencana() {
        // syarat[0] selalu benar, [1] ada blok jika, [2] ada blok ulangi.
        boolean[] syarat = {true, false, false};
        for (Blok b : blok) {
            if (b instanceof JikaBlok) syarat[1] = true;
            if (b instanceof UlangiBlok) syarat[2] = true;
        }
        // Tiap lencana yang didapat = 10 poin.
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
            // tingkat = berapa blok pembuka yang belum ditutup di atas blok ini.
            int tingkat = 0;
            for (int k = 0; k < i; k++) {
                if (blok.get(k) instanceof JikaBlok || blok.get(k) instanceof UlangiBlok) tingkat++;
                if (blok.get(k) instanceof SelesaiBlok) tingkat--;
            }
            if (b instanceof LainnyaBlok || b instanceof SelesaiBlok) tingkat--;
            // Makin dalam, makin geser ke kanan.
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

    // Titik awal program: buka jendela.
    public static void main(String[] args) {
        new CodeEquity().setVisible(true);
    }
}