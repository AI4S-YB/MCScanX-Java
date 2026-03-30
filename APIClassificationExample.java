import org.mcscanx.api.MCScanXAPI;
import org.mcscanx.api.ClassificationResult;

public class APIClassificationExample {
    public static void main(String[] args) {
        try {
            // 使用API进行分类
            MCScanXAPI api = new MCScanXAPI();
            
            // 调用API的完整分类方法
            ClassificationResult result = api.classifyFromMCScanXResults(
                "program/MCScanX-master/data/at.gff",           // GFF文件
                "program/MCScanX-master/data/at.blast",         // BLAST文件
                "program/MCScanX-master/data/at_java.collinearity", // Collinearity文件
                "api_complete_results.gene_type"                // 输出文件
            );
            
            System.out.println("API classification finished!");
            System.out.println("Results saved to: " + result.getGeneTypeFile());
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}