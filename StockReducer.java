package XU_BRANCH_V5;

import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;
import org.apache.hadoop.mapreduce.lib.output.MultipleOutputs;

import java.io.IOException;
import java.util.*;

public class StockReducer extends Reducer<Text, AlphaStats, NullWritable, Text> {

    private MultipleOutputs<NullWritable, Text> mos;

    @Override
    protected void setup(Context context) throws IOException, InterruptedException {
        mos = new MultipleOutputs<>(context);
    }

    @Override
    protected void reduce(Text key, Iterable<AlphaStats> values, Context context)
            throws IOException, InterruptedException {

        Map<String, double[]> sumMap = new HashMap<>();
        Map<String, int[]> countMap = new HashMap<>();

        for (AlphaStats val : values) {
            String time = val.getTradeTime();
            double[] incomingAlphas = val.getAlphas();

            sumMap.putIfAbsent(time, new double[20]);
            countMap.putIfAbsent(time, new int[20]);

            double[] currentSums = sumMap.get(time);
            int[] currentCounts = countMap.get(time);

            for (int i = 0; i < 20; i++) {
                double v = incomingAlphas[i];
                if (!Double.isNaN(v)) {
                    currentSums[i] += v;
                    currentCounts[i]++;
                }
            }
        }

        List<String> sortedTimes = new ArrayList<>(sumMap.keySet());
        Collections.sort(sortedTimes);

        StringBuilder header = new StringBuilder("tradeTime");
        for (int i = 1; i <= 20; i++) header.append(",alpha_").append(i);

        String baseOutputPath = key.toString() + "/snapshot";
        mos.write(NullWritable.get(), new Text(header.toString()), baseOutputPath);

        StringBuilder sb = new StringBuilder();

        for (String time : sortedTimes) {
            double[] sums = sumMap.get(time);
            int[] counts = countMap.get(time);

            sb.setLength(0);
            sb.append(time);

            for (int i = 0; i < 20; i++) {
                sb.append(",");
                if (counts[i] > 0) {
                    sb.append(String.format("%.6f", sums[i] / counts[i]));
                } else {
                    sb.append("NaN");
                }
            }
            mos.write(NullWritable.get(), new Text(sb.toString()), baseOutputPath);
        }
    }

    @Override
    protected void cleanup(Context context) throws IOException, InterruptedException {
        mos.close();
    }
}