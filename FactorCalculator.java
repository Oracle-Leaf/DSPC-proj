package XU_BRANCH_V5;

import java.util.LinkedList;

/**
 * This class is purely for computation of 20 alpha factors.
 */
public class FactorCalculator {

    private static final int N = 5;
    /* avoiding the zero-denominator pitfall */
    private static final double EPSILON = 1e-7;

    public static double[] calculate(LinkedList<FastLOBData> window) {
        double[] alphas = new double[20];

        /* if the window is null (reading wrong data), we return a NaN alpha in case of throwing out exception*/
        if (window == null || window.isEmpty()) {
            for(int i=0; i<20; i++) alphas[i] = Double.NaN;
            return alphas;
        }

        /* reading data */
        FastLOBData curr = window.getLast();
        FastLOBData prev = getLagged(window, 1);

        double[] bp = curr.getBidPrices();
        double[] bv = curr.getBidVolumes();
        double[] ap = curr.getAskPrices();
        double[] av = curr.getAskVolumes();

        /* do some pre-calculation for some data that may be reused to avoid repeated computation */
        double sumBvN = 0;
        double sumAvN = 0;
        for (int i = 0; i < N; i++) {
            sumBvN += bv[i];
            sumAvN += av[i];
        }

        /**
         *  To avoid 'Array Index Out of Bounds', we use try.
         *  The following are the computation of 20 alpha factors
         */

        try {
            /* static data that don't need any historical data (the data before current t) */
            alphas[0] = ap[0] - bp[0];
            alphas[1] = div(ap[0] - bp[0], (ap[0] + bp[0]) / 2.0);
            alphas[2] = (ap[0] + bp[0]) / 2.0;
            alphas[3] = div(bv[0] - av[0], bv[0] + av[0]);
            alphas[4] = div(sumBvN - sumAvN, sumBvN + sumAvN);
            alphas[5] = sumBvN;
            alphas[6] = sumAvN;
            alphas[7] = sumBvN - sumAvN;
            alphas[8] = div(sumBvN, sumAvN);

            double tBid = curr.getTotalBidVol();
            double tAsk = curr.getTotalAskVol();
            alphas[9] = div(tBid - tAsk, tBid + tAsk);

            double sumBpBv = 0;
            for (int i = 0; i < N; i++) sumBpBv += bp[i] * bv[i];
            alphas[10] = div(sumBpBv, sumBvN);

            double sumApAv = 0;
            for (int i = 0; i < N; i++) sumApAv += ap[i] * av[i];
            alphas[11] = div(sumApAv, sumAvN);

            alphas[12] = div(sumBpBv + sumApAv, sumBvN + sumAvN);
            alphas[13] = alphas[11] - alphas[10]; // vwapAsk - vwapBid
            alphas[14] = (sumBvN / N) - (sumAvN / N);

            double decayBv = 0, decayAv = 0;
            for (int i = 0; i < N; i++) {
                double w = i + 1.0;
                decayBv += bv[i] / w;
                decayAv += av[i] / w;
            }
            alphas[15] = div(decayBv - decayAv, decayBv + decayAv);

            alphas[19] = div(ap[0] - bp[0], sumBvN + sumAvN);

        } catch (Exception e) {
            // ignore
        }

        /* dynamic factors that depends on some historical data */
        if (prev == null) {
            alphas[16] = Double.NaN;
            alphas[17] = Double.NaN;
            alphas[18] = Double.NaN;
        } else {
            alphas[16] = ap[0] - prev.getAskPrices()[0];
            double midT = (ap[0] + bp[0]) / 2.0;
            double midPrev = (prev.getAskPrices()[0] + prev.getBidPrices()[0]) / 2.0;
            alphas[17] = midT - midPrev;

            double prevSumBv = 0, prevSumAv = 0;
            double[] prevBv = prev.getBidVolumes();
            double[] prevAv = prev.getAskVolumes();
            for(int i=0; i<N; i++) {
                prevSumBv += prevBv[i];
                prevSumAv += prevAv[i];
            }
            double ratioT = div(sumBvN, sumAvN);
            double ratioPrev = div(prevSumBv, prevSumAv);
            alphas[18] = ratioT - ratioPrev;
        }

        return alphas;
    }

    /* rewrite 'divide' use epsilon to avoid zero-denominator, allowing for large value */
    private static double div(double n, double d) {
        return n / (d + EPSILON);
    }

    /* function for getting historical data */
    private static FastLOBData getLagged(LinkedList<FastLOBData> window, int lag) {
        if (window.size() <= lag) return null;
        return window.get(window.size() - 1 - lag);
    }
}