package XU_BRANCH_V5;

/**
 * The traditional method of splitting and extracting the string will consume lots of waste, where many columns in the
 * csv is useless.
 * As the data is well organized, we use pointer to rapidly grab the data we want, and without wasting storage.
 */
public class FastLOBData {
    private String tradeTime;
    /* fields for storing data */
    private double[] bidPrices = new double[10];
    private double[] bidVolumes = new double[10];
    private double[] askPrices = new double[10];
    private double[] askVolumes = new double[10];
    private double totalBidVol;
    private double totalAskVol;

    // 快速解析，不使用 split
    public boolean parseFast(String line) {
        try {
            /* starting place of the pointer */
            int currentPos = 0;
            /* place of next comma */
            int nextComma = 0;
            /* current column */
            int colIndex = 0;

            /* loop until the pointer move to the end of the string */
            while (currentPos < line.length()) {

                /* searching for next comma */
                /* if there is no comma, it indicates the last column */
                nextComma = line.indexOf(',', currentPos);
                if (nextComma == -1) nextComma = line.length();

                /* take the snapshot of current string*/
                String val = line.substring(currentPos, nextComma);

                /* determine where to fill the data according to the column index */
                if (colIndex == 1) { // Time
                    this.tradeTime = formatTimeFast(val);
                } else if (colIndex == 12) {
                    this.totalBidVol = parseDouble(val);
                } else if (colIndex == 13) {
                    this.totalAskVol = parseDouble(val);
                } else if (colIndex >= 17) {
                    /* process the bp, bv, av, ap */
                    /* from 17th column, every 4 columns is collected as a level of data */
                    int offset = colIndex - 17;
                    if (offset < 40) {
                        int level = offset / 4;
                        int type = offset % 4; // 0=bp, 1=bv, 2=ap, 3=av
                        double d = parseDouble(val);
                        if (type == 0) bidPrices[level] = d;
                        else if (type == 1) bidVolumes[level] = d;
                        else if (type == 2) askPrices[level] = d;
                        else if (type == 3) askVolumes[level] = d;
                    }
                }

                /* move the pointer */
                currentPos = nextComma + 1;
                colIndex++;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * We do a deep copy of the processed data instead of assigning by reference, so that we can correctly save the
     * historical data.
     * We can also create a new instance for each row, but that will consume lots of space.
     */
    public FastLOBData cloneData() {
        FastLOBData copy = new FastLOBData();
        copy.tradeTime = this.tradeTime;
        copy.totalBidVol = this.totalBidVol;
        copy.totalAskVol = this.totalAskVol;
        System.arraycopy(this.bidPrices, 0, copy.bidPrices, 0, 10);
        System.arraycopy(this.bidVolumes, 0, copy.bidVolumes, 0, 10);
        System.arraycopy(this.askPrices, 0, copy.askPrices, 0, 10);
        System.arraycopy(this.askVolumes, 0, copy.askVolumes, 0, 10);
        return copy;
    }

    /**
     * to align the time string so that we can compare the time in correct logic
     * for ex, 93000 will lie after 140000, because the first character 9 is larger than 1. But if we transform it into
     * 093000, the error won't occur
     */
    private String formatTimeFast(String raw) {
        if (raw == null) return null;
        if (raw.length() == 5) {
            return "0" + raw; // 93000 -> 093000
        }
        return raw; // 145700 -> 145700
    }

    /**
     * To safely transform string into double.
     * If there is some bad data in the csv, the process will proceed instead of crashing, so that we can see at least
     * some result.
     */
    private double parseDouble(String s) {
        if (s == null || s.isEmpty()) return 0.0;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /* Getters */
    public String getTradeTime() { return tradeTime; }
    public double[] getBidPrices() { return bidPrices; }
    public double[] getBidVolumes() { return bidVolumes; }
    public double[] getAskPrices() { return askPrices; }
    public double[] getAskVolumes() { return askVolumes; }
    public double getTotalBidVol() { return totalBidVol; }
    public double getTotalAskVol() { return totalAskVol; }
}