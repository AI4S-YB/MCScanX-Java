# 如何调用 classifyFromMCScanXResults(gff, blast, collinearity, output) 方法

## 📋 方法签名
```java
public void classifyFromMCScanXResults(
    String gffFile,         // GFF文件路径
    String blastFile,       // BLAST文件路径  
    String collinearityFile, // Collinearity文件路径
    String geneTypeFile     // 输出文件路径
) throws IOException
```

## 🎯 调用方式

### 1. 直接调用（最简单）
```java
import org.mcscanx.classifier.DuplicateGeneClassifier;

public class Example1 {
    public static void main(String[] args) {
        try {
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            
            classifier.classifyFromMCScanXResults(
                "data/species.gff",        // 基因位置文件
                "data/species.blast",      // BLAST相似性文件
                "data/species.collinearity", // MCScanX结果文件
                "output/results.gene_type"   // 分类结果输出
            );
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
```

### 2. 通过 MCScanXAPI 调用
```java
import org.mcscanx.api.MCScanXAPI;
import org.mcscanx.api.ClassificationResult;

public class Example2 {
    public static void main(String[] args) {
        try {
            MCScanXAPI api = new MCScanXAPI();
            
            ClassificationResult result = api.classifyFromMCScanXResults(
                "data/species.gff",
                "data/species.blast", 
                "data/species.collinearity",
                "output/results.gene_type"
            );
            
            System.out.println("Results: " + result.getGeneTypeFile());
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
```

### 3. 使用配置对象调用
```java
import org.mcscanx.classifier.DuplicateGeneClassifier;
import org.mcscanx.config.InputFiles;
import org.mcscanx.config.OutputOptions;

public class Example3 {
    public static void main(String[] args) {
        try {
            // 配置输入文件
            InputFiles input = InputFiles.builder()
                .gffFile("data/species.gff")
                .similarityFile("data/species.blast")      // 关键：设置BLAST文件
                .collinearityFile("data/species.collinearity")
                .build();
            
            // 配置输出选项
            OutputOptions output = OutputOptions.builder()
                .geneTypeFile("output/results.gene_type")
                .build();
            
            // 执行分类
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            classifier.classifyFromMCScanXResults(input, output);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
```

### 4. 自定义参数调用
```java
import org.mcscanx.classifier.DuplicateGeneClassifier;
import org.mcscanx.core.SyntenyParameters;

public class Example4 {
    public static void main(String[] args) {
        try {
            // 自定义参数
            SyntenyParameters params = new SyntenyParameters();
            params.setEValue(1e-10);      // 更严格的E-value
            params.setMatchSize(5);       // 最小synteny块大小
            params.setNProximal(20);      // Proximal基因距离
            
            // 创建并配置分类器
            DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
            classifier.setParameters(params);
            
            // 执行分类
            classifier.classifyFromMCScanXResults(
                "data/species.gff",
                "data/species.blast",
                "data/species.collinearity", 
                "output/custom_results.gene_type"
            );
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
```

## 📁 输入文件要求

### 1. GFF文件格式
```
at1	1	11649	AT1G01010
at1	3631	5899	AT1G01020  
at1	6790	8737	AT1G01030
```

### 2. BLAST文件格式 (m8 format)
```
AT1G01010	AT1G01020	85.5	200	29	0	1	200	1	200	1e-50	180
AT1G01010	AT1G01030	78.2	180	39	0	1	180	1	180	2e-40	150
```

### 3. Collinearity文件格式
```
## Alignment 0: score=8871.0 e_value=0.00e+00 N=188 at1&at1 plus
  0-  0:	AT1G17240	AT1G72300	1.00e+00
  0-  1:	AT1G17290	AT1G72330	1.00e+00
```

## 📊 输出结果

输出文件包含每个基因的分类结果（新版本包含3列）：
```
Gene	gene_type	type_name
AT1G01010	2	proximal
AT1G01020	4	segmental  
AT1G01030	3	tandem
AT1G01040	0	singleton
AT1G01050	1	dispersed
```

**列说明**：
- **Column 1**: 基因名称
- **Column 2**: 数字代码 (0=singleton, 1=dispersed, 2=proximal, 3=tandem, 4=segmental)
- **Column 3**: 类型名称 (便于阅读和过滤)

**数据分析示例**：
```bash
# 统计各类型分布
cut -f3 results.gene_type | sort | uniq -c | sort -nr

# 提取特定类型基因
grep "tandem" results.gene_type > tandem_genes.txt
grep "segmental" results.gene_type > segmental_genes.txt

# 在电子表格中打开文件，按类型排序或过滤
```

## ⚡ 性能对比

| 方法 | 时间 | 分类类型 | 推荐场景 |
|------|------|----------|----------|
| 仅collinearity | ~200ms | 2种 | 快速segmental检测 |
| BLAST+collinearity | ~1800ms | 5种 | 完整重复分析 |

## 🔥 最佳实践

1. **文件路径**: 使用绝对路径或确保相对路径正确
2. **内存设置**: 大数据集时增加JVM内存: `java -Xmx4G ...`
3. **参数调优**: 根据物种特性调整E-value和距离参数
4. **错误处理**: 始终使用try-catch处理IOException

这就是调用完整分类方法的全部方式！选择最适合您需求的调用方式即可。