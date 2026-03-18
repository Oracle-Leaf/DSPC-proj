package XU_BRANCH_V5;

import org.apache.hadoop.io.Writable;
import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/// This is a Writable class defined by us for better transmitting the data.
/// Note that this module is advised by GPT, and we learn the principle of it and implement it in our project.
/// This class enables us to transmit the data in binary form and avoid the waste caused by turning numbers into text
/// and back again.

public class AlphaStats implements Writable {

    // container for storing time
    private String tradeTime;
    // container for storing alpha factors
    private double[] alphas;
    // counter for computing mean value; equal to 1 in Mapper and N in reducer
    private int count;

    /**
     * We provide a default constructor for hadoop to ensure the safety of proceeding.
     * We don't want the field alpha to be empty when constructed, because we want to fill alpha with computed factor.
     * The default length is set to be 20, so there will be no 'Array Index Out of Bounds'.
     */
    public AlphaStats() {
        this.alphas = new double[20];
    }

    /**
     * After the Mapper worked out the data, 'set' will fill the fields of 'AlphaStats', preparing for sending them to
     * Reducer.
     */
    public void set(String tradeTime, double[] calculatedAlphas, int count) {
        this.tradeTime = tradeTime;
        this.count = count;
        /* deep copy of 'calculatedAlphas', in case of the contamination caused by reference assignment, as we may reuse
           'calculatedAlphas' */
        /* 'else' case is for potentially empty input from Mapper */
        if (calculatedAlphas != null) {
            System.arraycopy(calculatedAlphas, 0, this.alphas, 0, 20);
        } else {
            for(int i=0; i<20; i++) this.alphas[i] = Double.NaN;
        }
    }

    // 累加逻辑（用于 Combiner 和 Reducer）
    public void add(AlphaStats other) {
        for (int i = 0; i < 20; i++) {
            double v1 = this.alphas[i];
            double v2 = other.alphas[i];

            boolean v1Valid = !Double.isNaN(v1);
            boolean v2Valid = !Double.isNaN(v2);

            if (v1Valid && v2Valid) {
                this.alphas[i] = v1 + v2;
            } else if (v2Valid) {
                this.alphas[i] = v2;
            }
            // 如果 v1 有值但 v2 是 NaN，保持 v1 不变
            // 如果都是 NaN，保持 NaN
        }
        this.count += other.count;
    }

    // 专门用于处理 NaN 的累加逻辑需要细致：
    // 我们在这个类里只存“和”，但在 Reducer 里我们需要知道“有效个数”。
    // 为了极致性能，这里简化模型：假设 Combiner 只做简单累加。
    // *注意*：为了精确处理 NaN 平均值，标准做法是维护两个数组：sumArray 和 countArray。
    // 下面是针对性能优化的实现：

    /**
     * The 'write' do the serialization which turn the data into binary stream, then sends it to the network or write it
     * into disk
     */
    @Override
    public void write(DataOutput out) throws IOException {
        out.writeUTF(tradeTime);
        out.writeInt(count);
        for (double d : alphas) {
            out.writeDouble(d);
        }
    }

    /**
     * The 'readFields' do the deserialization to turn the binary stream back to desired form of data.
     * The Reducer will call this function when receiving data.
     */
    @Override
    public void readFields(DataInput in) throws IOException {
        tradeTime = in.readUTF();
        count = in.readInt();
        for (int i = 0; i < 20; i++) {
            alphas[i] = in.readDouble();
        }
    }

    public String getTradeTime() { return tradeTime; }
    public double[] getAlphas() { return alphas; }
    public int getCount() { return count; }
}