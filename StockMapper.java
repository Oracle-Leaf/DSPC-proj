package XU_BRANCH_V5;

import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.hadoop.mapreduce.lib.input.FileSplit;
import java.io.IOException;
import java.util.LinkedList;

public class StockMapper extends Mapper<LongWritable, Text, Text, AlphaStats> {

    /* the window used to save data in most recent 50 t */
    private LinkedList<FastLOBData> historyWindow = new LinkedList<>();
    private static final int MAX_WINDOW_SIZE = 50;

    /* keep record of the file we are processing*/
    private String currentFilePath = "";

    /* the Key and Value for output */
    /* we reuse these fields instead of create new ones each time, save for the time and storage */
    private Text outKey = new Text();
    private AlphaStats outValue = new AlphaStats();

    /* allow us to reuse the established FastLOBData instance to save for time and storage */
    private FastLOBData tempLOB = new FastLOBData();

    /* set the start time and end time */
    private static final String START_TIME = "093000";
    private static final String END_TIME   = "150000";

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {

        FileSplit fileSplit = (FileSplit) context.getInputSplit();
        String filePath = fileSplit.getPath().toString();

        /* for different stock, we clear the historical window to ensure that current process only deal with this stock
        * not the past stock */
        if (!filePath.equals(currentFilePath)) {
            historyWindow.clear();
            currentFilePath = filePath;
        }

        /* call the parseFast from FastLOBData to analyze the text */
        boolean parseSuccess = tempLOB.parseFast(value.toString());
        /* if the data is bad, we skip it to proceed our process */
        if (!parseSuccess) return;

        String t = tempLOB.getTradeTime();
        if (t == null) return;

        // ==========================================
        // 【逻辑正确】先入窗口，再过滤时间
        // 保证 Alpha 16-18 (滞后因子) 能取到前一秒数据
        // ==========================================
        /**/
        historyWindow.add(tempLOB.cloneData());
        if (historyWindow.size() > MAX_WINDOW_SIZE) {
            historyWindow.removeFirst();
        }

        // 入完窗口后再判断是否输出
        if (t.compareTo(START_TIME) < 0 || t.compareTo(END_TIME) > 0) {
            return;
        }

        /* calculate the factor using the FactorCalculator */
        double[] alphas = FactorCalculator.calculate(historyWindow);

        /* we preserve 6 digit after the decimal point */
        /* We use 'Math.round' instead of 'DecimalFormat' to improve the speed. */
        for (int i = 0; i < alphas.length; i++) {
            double v = alphas[i];
            if (!Double.isNaN(v) && !Double.isInfinite(v)) {
                // time 1 billion -> round up -> divide by 1 billion
                alphas[i] = Math.round(v * 1000000.0) / 1000000.0;
            }
        }

        /* output the result as the input of the Reducer */
        String dateDir = fileSplit.getPath().getParent().getParent().getName();
        /* Key ->date */
        outKey.set(dateDir);
        /* Value -> time + factor array + counter */
        outValue.set(t, alphas, 1);

        context.write(outKey, outValue);
    }
}