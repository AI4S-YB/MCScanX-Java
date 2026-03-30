import org.mcscanx.classifier.DuplicateGeneClassifier;
import org.mcscanx.core.SyntenyParameters;

public class ParameterizedClassificationExample {
    public static void main(String[] args) {
        try {
            // 创建并配置参数
            SyntenyParameters params = new SyntenyParameters();
            params.setEValue(1e-10);        // 设置更严格的E-value阈值
            params.setMatchSize(3);         // 设置最小匹配大小
            params.setNProximal(10);        // 设置proximal距离
            
            // 创建分类器并设置参数
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            classifier.setParameters(params);
            
            // 调用完整分类
            classifier.classifyFromMCScanXResults(
                "program/MCScanX-master/data/at.gff",
                "program/MCScanX-master/data/at.blast", 
                "program/MCScanX-master/data/at_java.collinearity",
                "custom_params_results.gene_type"
            );
            
            System.out.println("Classification with custom parameters finished!");
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}