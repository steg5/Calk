package com.example.gryntsivgames.farm;

import java.util.ArrayList;
import java.util.Random;

// Боти «Ферма люкс». Чесні: бачать лише відкриті ферми, банк і собак (прихованого в грі немає), кубики не передбачають.
// Хід бота: необов'язкова пропозиція обміну гравцю (рівень 2+, якщо ввімкнено), необов'язковий обмін з банком, кидок.
// Кожен виклик act виконує одну дію рушія: після обміну чи пропозиції наступний виклик кидає кубики.
// Хід обирається за точним сподіванням оцінки ферми після кидка (усі 25 комбінацій граней кубиків).
// Рівні різняться точністю рішень і набором прийомів:
// 0 Аматор (часто просто кидає, до оцінок додається великий шум, без собак), 1 Студент (помірний шум, без собак),
// 2 Геній (малий шум, собаки, обмін між гравцями), 3 Легенда (без шуму, собаки, обмін між гравцями).
// Хост: act(engine, seat) у свою чергу бота; reply(engine, seat), коли адресат пропозиції обміну бот.
public class FBot {
    public static final int AMATEUR = 0, STUDENT = 1, GENIUS = 2, LEGEND = 3;
    public static final String[] NAMES = {"Аматор", "Студент", "Геній", "Легенда"};

    // параметри оцінної функції ферми (підібрані самогрою ботів):
    // 0..4 вага вартості виду (майбутній приріст), 5..9 бонус «вид є», 10 малий пес, 11 великий пес,
    // 12 поріг числа качок (понад нього качки важать менше), 13 вага качок понад поріг, 14 зарезервовано,
    // 15 мінімальний виграш оцінки для пропозиції чи згоди на обмін між гравцями
    private static final double[] PG = {3.2, 1.2667, 1.5, 1.875, 1.875, 13.33, 90, 60, 53.33, 100, 25, 40, 17.78, 0.3, 0.9, 2.0};
    // для рівнів без собак (Аматор, Студент)
    private static final double[] PS = {3.2, 1.2667, 1.7, 2.075, 1.875, 13.33, 90, 60, 27.21, 140, 0, 0, 17.78, 0.3, 0.9, 2.0};
    // розкид помилок у рішеннях за рівнями: до оцінки кожного варіанта додається гаусівський шум
    private static final double[] SIGMA = {60, 14, 14, 0};
    // імовірність (%), що Аматор у свій хід просто кидає без обміну
    private static final int AMATEUR_SKIP = 50;

    private static final double WINV = 5000;
    private static final double[] P1 = {6 / 12.0, 2 / 12.0, 2 / 12.0, 1 / 12.0, 1 / 12.0};
    private static final int[] F1 = {0, 1, 2, 4, FEngine.FOX};
    private static final double[] P2 = {6 / 12.0, 3 / 12.0, 1 / 12.0, 1 / 12.0, 1 / 12.0};
    private static final int[] F2 = {0, 1, 2, 3, FEngine.BEAR};

    public final int level;
    private final Random rnd;
    private final double[] w;
    private int decided = -1, offered = -1;

    public FBot(int level, Random rnd) {
        this.level = Math.max(0, Math.min(3, level));
        this.rnd = rnd;
        this.w = this.level <= STUDENT ? PS : PG;
    }

    // ---------- уявна ферма для розрахунку ----------
    private static final class S {
        final int[] f = new int[FEngine.KINDS];
        final int[] bank = new int[FEngine.KINDS];
        boolean small, big;

        void set(S o) {
            System.arraycopy(o.f, 0, f, 0, FEngine.KINDS);
            System.arraycopy(o.bank, 0, bank, 0, FEngine.KINDS);
            small = o.small;
            big = o.big;
        }

        boolean all() {
            for (int k = 0; k < FEngine.KINDS; k++) if (f[k] <= 0) return false;
            return true;
        }

        int animals() {
            int s = 0;
            for (int k = 0; k < FEngine.KINDS; k++) s += f[k];
            return s;
        }

        // скільки разів можна виконати курс (те саме, що FEngine.maxTimes)
        int max(int rate, boolean up) {
            int lo = FEngine.RATE_LOW[rate], nn = FEngine.RATE_N[rate];
            if (rate >= 4) {
                boolean dog = rate == 4 ? small : big;
                if (up) return (!dog && f[lo] >= 1) ? 1 : 0;
                return (dog && bank[lo] >= 1) ? 1 : 0;
            }
            int hi = lo + 1;
            if (up) return Math.min(f[lo] / nn, bank[hi]);
            return Math.min(f[hi], bank[lo] / nn);
        }

        void op(int rate, boolean up, int times) {
            int lo = FEngine.RATE_LOW[rate], nn = FEngine.RATE_N[rate];
            if (rate >= 4) {
                if (up) {
                    f[lo]--;
                    bank[lo]++;
                    if (rate == 4) small = true;
                    else big = true;
                } else {
                    if (rate == 4) small = false;
                    else big = false;
                    f[lo]++;
                    bank[lo]--;
                }
                return;
            }
            int hi = lo + 1;
            if (up) {
                f[lo] -= nn * times;
                bank[lo] += nn * times;
                f[hi] += times;
                bank[hi] -= times;
            } else {
                f[hi] -= times;
                bank[hi] += times;
                f[lo] += nn * times;
                bank[lo] -= nn * times;
            }
        }

        // кидок: напад, потім розведення (як у FEngine.roll)
        void roll(int a, int b) {
            boolean[] hit = new boolean[FEngine.KINDS];
            if (a == FEngine.FOX) {
                if (small) {
                    small = false;
                } else {
                    take(FEngine.DUCK, hit);
                    take(FEngine.GOAT, hit);
                }
            }
            if (b == FEngine.BEAR) {
                if (big) {
                    big = false;
                } else {
                    take(FEngine.PIG, hit);
                    take(FEngine.COW, hit);
                    take(FEngine.HORSE, hit);
                }
            }
            int[] r = new int[FEngine.KINDS];
            if (a < FEngine.KINDS) r[a]++;
            if (b < FEngine.KINDS) r[b]++;
            for (int k = 0; k < FEngine.KINDS; k++) {
                if (r[k] == 0 || hit[k]) continue;
                int g = Math.min((f[k] + r[k]) / 2, bank[k]);
                f[k] += g;
                bank[k] -= g;
            }
            if (animals() == 0 && !small && !big && bank[FEngine.DUCK] > 0) {
                f[FEngine.DUCK]++;
                bank[FEngine.DUCK]--;
            }
        }

        private void take(int k, boolean[] hit) {
            hit[k] = true;
            bank[k] += f[k];
            f[k] = 0;
        }
    }

    private S from(FEngine e, int p) {
        S s = new S();
        System.arraycopy(e.farm[p], 0, s.f, 0, FEngine.KINDS);
        System.arraycopy(e.bank, 0, s.bank, 0, FEngine.KINDS);
        s.small = e.small[p];
        s.big = e.big[p];
        return s;
    }

    // ---------- оцінка ----------
    private double phi(S s, boolean dogs) {
        double v = 0;
        for (int k = 0; k < FEngine.KINDS; k++) {
            double c = s.f[k];
            if (k == 0 && c > w[12]) c = w[12] + (c - w[12]) * w[13];
            v += c * FEngine.VAL[k] * w[k];
            if (s.f[k] >= 1) v += w[5 + k];
        }
        if (dogs) {
            if (s.small) v += w[10];
            if (s.big) v += w[11];
        }
        return v;
    }

    private static final class Op {
        final int rate, times;
        final boolean up;

        Op(int rate, boolean up, int times) {
            this.rate = rate;
            this.up = up;
            this.times = times;
        }
    }

    private ArrayList<Op> ops(S s, boolean dogs) {
        ArrayList<Op> l = new ArrayList<Op>();
        for (int r = 0; r < FEngine.RATES; r++) {
            if (r >= 4 && !dogs) continue;
            for (int u = 0; u < 2; u++) {
                boolean up = u == 1;
                int m = s.max(r, up);
                for (int t = 1; t <= m; t++) l.add(new Op(r, up, t));
            }
        }
        return l;
    }

    // сподівана оцінка після кидка (по 25 комбінаціях граней)
    private double afterRoll(S t, boolean dogs) {
        double sum = 0;
        S u = new S();
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                u.set(t);
                u.roll(F1[i], F2[j]);
                sum += P1[i] * P2[j] * (u.all() ? WINV : phi(u, dogs));
            }
        }
        return sum;
    }

    // оцінка ходу з s (обмін або без нього, потім кидок); bestOut[0] = обраний обмін (null = без обміну);
    // sigma > 0: до оцінки кожного варіанта додається шум (помилки слабших рівнів)
    private double best(S s, boolean dogs, Op[] bestOut, double sigma) {
        double bv = afterRoll(s, dogs) + (sigma > 0 ? sigma * rnd.nextGaussian() : 0);
        Op bo = null;
        S t = new S();
        for (Op o : ops(s, dogs)) {
            t.set(s);
            t.op(o.rate, o.up, o.times);
            double v = t.all() ? WINV : afterRoll(t, dogs);
            if (sigma > 0 && !t.all()) v += sigma * rnd.nextGaussian();
            if (v > bv + 1e-9) {
                bv = v;
                bo = o;
            }
        }
        if (bestOut != null) bestOut[0] = bo;
        return bv;
    }

    // ---------- вибір обміну з банком ----------
    private Op chooseOp(FEngine e, int p) {
        if (!e.canExchange(p)) return null;
        S s = from(e, p);
        if (level == AMATEUR && rnd.nextInt(100) < AMATEUR_SKIP) return null;
        boolean dogs = level >= GENIUS;
        // перемога обміном
        S t = new S();
        for (Op o : ops(s, true)) {
            t.set(s);
            t.op(o.rate, o.up, o.times);
            if (t.all()) return o;
        }
        Op[] out = new Op[1];
        best(s, dogs, out, SIGMA[level]);
        return out[0];
    }

    // ---------- обмін між гравцями ----------
    private double v1(S s, boolean dogs) {
        return s.all() ? WINV : best(s, dogs, null, 0);
    }

    // пропозиція {кому, що віддаю, скільки, що хочу, скільки}; null, якщо вигідної немає
    private int[] bestOffer(FEngine e, int p) {
        S s = from(e, p);
        double bv = v1(s, true) + w[15];
        int[] pick = null;
        for (int to = 0; to < e.n; to++) {
            if (to == p || !e.isActive(to)) continue;
            for (int a = 0; a < FEngine.KINDS; a++) {
                for (int b = 0; b < FEngine.KINDS; b++) {
                    if (a == b) continue;
                    for (int na = 1; na <= 12; na++) {
                        int val = FEngine.VAL[a] * na;
                        if (val % FEngine.VAL[b] != 0) continue;
                        int nb = val / FEngine.VAL[b];
                        if (nb > 12 || s.f[a] < na || e.farm[to][b] < nb) continue;
                        // не дарувати суперникові перемогу і пропонувати лише те, що вигідне й йому
                        S o0 = from(e, to);
                        S o = from(e, to);
                        o.f[a] += na;
                        o.f[b] -= nb;
                        if (o.all()) continue;
                        if (v1(o, true) <= v1(o0, true) + w[15]) continue;
                        S t = new S();
                        t.set(s);
                        t.f[a] -= na;
                        t.f[b] += nb;
                        double v = v1(t, true);
                        if (v > bv) {
                            bv = v;
                            pick = new int[]{to, a, na, b, nb};
                        }
                    }
                }
            }
        }
        return pick;
    }

    // чи погодитись на пропозицію, адресовану q
    private boolean accept(FEngine e, int q) {
        int p = e.pendFrom;
        S pr = from(e, p);
        pr.f[e.pendGive] -= e.pendGiveN;
        pr.f[e.pendGet] += e.pendGetN;
        if (pr.all()) return false;
        S s = from(e, q);
        S t = from(e, q);
        t.f[e.pendGet] -= e.pendGetN;
        t.f[e.pendGive] += e.pendGiveN;
        if (t.all()) return true;
        if (level == AMATEUR) return rnd.nextBoolean();
        if (level == STUDENT) return phi(t, false) > phi(s, false) + w[15];
        return v1(t, true) > v1(s, true) + w[15];
    }

    // ---------- дії для хоста ----------
    // виконує одну дію бота у свій хід; null = успіх
    public String act(FEngine e, int p) {
        if (e.phase != FEngine.PLAY || p != e.turn) return "Зараз не ваш хід";
        if (e.hasPending()) return "Очікується відповідь на пропозицію";
        try {
            if (decided != e.turnNo) {
                decided = e.turnNo;
                if (e.tradesOn && level >= GENIUS && !e.exDone && offered != e.turnNo) {
                    int[] o = bestOffer(e, p);
                    if (o != null) {
                        offered = e.turnNo;
                        decided = -1;
                        if (e.offer(p, o[0], o[1], o[2], o[3], o[4]) == null) return null;
                    }
                }
                Op op = chooseOp(e, p);
                if (op != null && e.exchange(p, op.rate, op.up, op.times) == null) return null;
            }
        } catch (RuntimeException ex) {
            // розрахунок зламався: просто кидаємо кубики
        }
        return e.roll(p);
    }

    // відповідь бота-адресата на пропозицію обміну; null = успіх
    public String reply(FEngine e, int q) {
        if (!e.hasPending() || e.pendTo != q) return "Немає пропозиції для вас";
        boolean ok;
        try {
            ok = accept(e, q);
        } catch (RuntimeException ex) {
            ok = false;
        }
        return e.respond(q, ok);
    }
}
