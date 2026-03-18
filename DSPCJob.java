package XU_BRANCH_V5;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.LazyOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

/**
 * This class is the DRIVER CLASS for the hadoop task. It is responsible for:
 * 1, setting job topology (telling the hadoop who is mapper and reducer);
 * 2, defining the output schema;
 * 3, Input/Output Specification;
 * 4, tuning parameter.
 */

public class DSPCJob {
    public static void main(String[] args) throws Exception {

        /* check the input parameter, the input path and output path */
        if (args.length != 2) {
            System.err.println("Usage: DSPCJob <input path> <output path>");
            System.exit(-1);
        }

        /* set the 'recursive = true' so that the Hadoop can read the data directory recursively */
        Configuration conf = new Configuration();
        conf.setBoolean("mapreduce.input.fileinputformat.input.dir.recursive", true);

        /**
         * In default, the hadoop will kill the JVM process after it process a split.
         * But the data has many stocks and is distributed in tremendous small files. If we repeat the above default
         * procedure for every split, we waste a lot of time.
         * So we do such optimization that we keep a JVM alive to continuously process multiple files, making it faster.
         */

        /* establish the job instance */
        Job job = Job.getInstance(conf, "DSPC Market Average Alpha V5 (Turbo)");
        /* tell hadoop where to find the Mapper and Reducer */
        job.setJarByClass(DSPCJob.class);

        /* binding the Mapper and Reducer */
        job.setMapperClass(StockMapper.class);
        job.setReducerClass(StockReducer.class);

        /* define the output schema of Mapper */
        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(AlphaStats.class);

        /* define the final output schema */
        job.setOutputKeyClass(NullWritable.class);
        job.setOutputValueClass(Text.class);

        /* set the output format */
        LazyOutputFormat.setOutputFormatClass(job, TextOutputFormat.class);

        /* set the input and output path */
        FileInputFormat.addInputPath(job, new Path(args[0]));
        FileOutputFormat.setOutputPath(job, new Path(args[1]));

        /**
         * 这里我就要用中文吐槽一下了，这似乎完全就是一个伪分布式。我记得课程一开始就说过我们每个人只有一个节点，然后强行模拟Hadoop集群功能的运行方
         * 式，结果就是reducer设置成 1 比我们一开始设置成其他参数都快，何意味。
         */
        job.setNumReduceTasks(1);

        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }
}