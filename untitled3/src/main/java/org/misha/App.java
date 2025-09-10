package org.misha;

import java.util.*;

public class App {

    // Русские алфавиты (включая Ё/ё)
    private static final String RU_UPPER = "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ";
    private static final String RU_LOWER = RU_UPPER.toLowerCase(Locale.ROOT);

    interface Cipher {
        String encrypt(String text);
        String decrypt(String text);
    }

    // ---------- Вспомогательные методы ----------
    private static boolean isRuUpper(char ch) { return RU_UPPER.indexOf(ch) >= 0; }
    private static boolean isRuLower(char ch) { return RU_LOWER.indexOf(ch) >= 0; }

    private static int indexInAlphabet(char ch, String alphabet) {
        return alphabet.indexOf(ch);
    }

    private static char shiftChar(char ch, int shift, String alphabet) {
        int n = alphabet.length();
        int idx = indexInAlphabet(ch, alphabet);
        if (idx < 0) return ch;
        int newIdx = Math.floorMod(idx + shift, n);
        return alphabet.charAt(newIdx);
    }

    // ---------- Шифр Цезаря ----------
    static class CaesarCipher implements Cipher {
        private final int shift;

        CaesarCipher(int shift) {
            this.shift = shift;
        }

        @Override
        public String encrypt(String text) {
            StringBuilder sb = new StringBuilder(text.length());
            for (char ch : text.toCharArray()) {
                if (isRuUpper(ch)) {
                    sb.append(shiftChar(ch, shift, RU_UPPER));
                } else if (isRuLower(ch)) {
                    sb.append(shiftChar(ch, shift, RU_LOWER));
                } else {
                    sb.append(ch);
                }
            }
            return sb.toString();
        }

        @Override
        public String decrypt(String text) {
            // Обратный сдвиг
            return new CaesarCipher(-shift).encrypt(text);
        }
    }

    // ---------- Атбаш ----------
    static class AtbashCipher implements Cipher {

        @Override
        public String encrypt(String text) {
            // Атбаш самодвойственный: encrypt == decrypt
            StringBuilder sb = new StringBuilder(text.length());
            for (char ch : text.toCharArray()) {
                if (isRuUpper(ch)) {
                    int idx = indexInAlphabet(ch, RU_UPPER);
                    int revIdx = RU_UPPER.length() - 1 - idx;
                    sb.append(RU_UPPER.charAt(revIdx));
                } else if (isRuLower(ch)) {
                    int idx = indexInAlphabet(ch, RU_LOWER);
                    int revIdx = RU_LOWER.length() - 1 - idx;
                    sb.append(RU_LOWER.charAt(revIdx));
                } else {
                    sb.append(ch);
                }
            }
            return sb.toString();
        }

        @Override
        public String decrypt(String text) {
            return encrypt(text);
        }
    }

    // ---------- «Камасутра» (попарная подстановка по ключевому слову) ----------
    static class KamasutraCipher implements Cipher {
        private final Map<Character, Character> map;

        KamasutraCipher(String keyword) {
            this.map = buildMap(normalizeKeyword(keyword));
        }

        private static String normalizeKeyword(String kw) {
            if (kw == null) return "";
            // Оставляем только русские буквы, приводим к ВЕРХНЕМУ регистру
            StringBuilder sb = new StringBuilder();
            for (char ch : kw.toCharArray()) {
                char up = Character.toUpperCase(ch);
                if (isRuUpper(up)) sb.append(up);
            }
            return sb.toString();
        }

        private static Map<Character, Character> buildMap(String keywordUpper) {
            // 1) Собираем «ключевой алфавит» (уникальные буквы ключа + недостающие буквы RU_UPPER)
            LinkedHashSet<Character> ordered = new LinkedHashSet<Character>();
            for (char c : keywordUpper.toCharArray()) ordered.add(c);
            for (char c : RU_UPPER.toCharArray()) ordered.add(c);

            List<Character> seq = new ArrayList<Character>(ordered);

            // 2) Попарные замены в ВЕРХНЕМ регистре
            Map<Character, Character> m = new HashMap<Character, Character>();
            for (int i = 0; i + 1 < seq.size(); i += 2) {
                char a = seq.get(i);
                char b = seq.get(i + 1);
                m.put(a, b);
                m.put(b, a);
            }
            // Если нечётное — последняя буква мапится сама в себя
            if (seq.size() % 2 == 1) {
                char last = seq.get(seq.size() - 1);
                m.put(last, last);
            }

            // 3) Распространяем на нижний регистр
            Map<Character, Character> full = new HashMap<Character, Character>();
            for (Map.Entry<Character, Character> e : m.entrySet()) {
                char upFrom = e.getKey();
                char upTo = e.getValue();
                full.put(upFrom, upTo);
                full.put(Character.toLowerCase(upFrom), Character.toLowerCase(upTo));
            }
            return full;
        }

        private String transform(String text) {
            StringBuilder sb = new StringBuilder(text.length());
            for (char ch : text.toCharArray()) {
                if (isRuUpper(ch) || isRuLower(ch)) {
                    Character mapped = map.get(ch);
                    sb.append(mapped != null ? mapped : ch);
                } else {
                    sb.append(ch);
                }
            }
            return sb.toString();
        }

        @Override
        public String encrypt(String text) {
            return transform(text);
        }

        @Override
        public String decrypt(String text) {
            return transform(text);
        }
    }

    // ---------- Меню и запуск ----------
    public static void main(String[] args) {
        // Scanner с UTF-8 для корректного ввода по-русски (консоль должна быть в UTF-8)
        Scanner sc = new Scanner(System.in, "UTF-8");

        System.out.println("Выберите режим:");
        System.out.println("1) Шифровать");
        System.out.println("2) Дешифровать");
        System.out.print("Ваш выбор: ");
        int mode = readInt(sc, 1, 2);

        System.out.println("\nВыберите шифр:");
        System.out.println("1) Цезарь");
        System.out.println("2) Атбаш");
        System.out.println("3) Камасутра (попарная подстановка по ключу)");
        System.out.print("Ваш выбор: ");
        int cipherChoice = readInt(sc, 1, 3);

        Cipher cipher;
        switch (cipherChoice) {
            case 1:
                System.out.print("\nВведите сдвиг (целое, можно отрицательное, например 3): ");
                int shift = readAnyInt(sc);
                cipher = new CaesarCipher(shift);
                break;
            case 2:
                cipher = new AtbashCipher();
                break;
            case 3:
                System.out.print("\nВведите ключевое слово для «Камасутры» (русские буквы). " +
                        "Пусто — используем «КАМАСУТРА»: ");
                String kw = sc.nextLine().trim();
                if (kw.isEmpty()) kw = "КАМАСУТРА";
                cipher = new KamasutraCipher(kw);
                break;
            default:
                throw new IllegalStateException("Неожиданный выбор.");
        }

        System.out.print("\nВведите текст: ");
        String text = sc.nextLine();

        String result = (mode == 1) ? cipher.encrypt(text) : cipher.decrypt(text);
        System.out.println("\nРезультат:");
        System.out.println(result);

        sc.close();
    }

    // Чтение целого с ограничением
    private static int readInt(Scanner sc, int min, int max) {
        while (true) {
            String line = sc.nextLine().trim();
            try {
                int v = Integer.parseInt(line);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) {}
            System.out.print("Повторите ввод (" + min + "-" + max + "): ");
        }
    }

    // Чтение любого целого (без ограничений)
    private static int readAnyInt(Scanner sc) {
        while (true) {
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException ignored) {
                System.out.print("Повторите ввод целого числа: ");
            }
        }
    }
}
