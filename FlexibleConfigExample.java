import org.mcscanx.classifier.DuplicateGeneClassifier;
import org.mcscanx.config.InputFiles;
import org.mcscanx.config.OutputOptions;

public class FlexibleConfigExample {
    public static void main(String[] args) {
        try {
            // 创建输入文件配置
            InputFiles inputFiles = InputFiles.builder()
                .gffFile("program/MCScanX-master/data/at.gff")
                .similarityFile("program/MCScanX-master/data/at.blast")  // BLAST文件
                .collinearityFile("program/MCScanX-master/data/at_java.collinearity")
                .build();
            
            // 创建输出配置
            OutputOptions outputOptions = OutputOptions.builder()
                .geneTypeFile("flexible_complete_results.gene_type")
                .build();
            
            // 创建分类器并调用
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            classifier.classifyFromMCScanXResults(inputFiles, outputOptions);
            
            System.out.println("Flexible configuration classification finished!");
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}