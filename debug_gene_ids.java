import java.io.*;
import java.util.*;

// 调试基因ID分配的小程序
public class debug_gene_ids {
    public static void main(String[] args) throws IOException {
        // 读取GFF文件并重现C++的基因ID分配逻辑
        String gffFile = "program/MCScanX-master/data/at.gff";
        
        Map<String, Gene> geneMap = new HashMap<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(gffFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    String[] fields = line.split("\t");
                    if (fields.length >= 4) {
                        String mol = fields[0];
                        String name = fields[1];
                        int mid = Integer.parseInt(fields[2]);
                        
                        Gene gene = new Gene();
                        gene.setMol(mol);
                        gene.setName(name);
                        gene.setMid(mid);
                        
                        geneMap.put(name, gene);
                    }
                }
            }
        }
        
        System.out.println("Total genes loaded: " + geneMap.size());
        
        // 重现C++的geneCmp排序
        List<Gene> allGenes = new ArrayList<>(geneMap.values());
        allGenes.sort((g1, g2) -> {
            String mol1 = g1.getMol();
            String mol2 = g2.getMol();
            int mid1 = g1.getMid();
            int mid2 = g2.getMid();
            String name1 = g1.getName();
            String name2 = g2.getName();
            
            // 精确复制C++ geneCmp逻辑
            if (mol1.equals(mol2) && mid1 < mid2) return -1;
            if (mol1.equals(mol2) && mid1 > mid2) return 1;
            if (mol1.compareTo(mol2) < 0) return -1;
            if (mol1.compareTo(mol2) > 0) return 1;
            if (mol1.equals(mol2) && mid1 == mid2) {
                return name1.compareTo(name2);
            }
            return 0;
        });
        
        // 分配基因ID
        for (int i = 0; i < allGenes.size(); i++) {
            allGenes.get(i).setGeneId(i);
        }
        
        // 输出前20个基因的信息用于调试
        System.out.println("\nFirst 20 genes with their IDs:");
        for (int i = 0; i < Math.min(20, allGenes.size()); i++) {
            Gene gene = allGenes.get(i);
            System.out.printf("%d: %s (%s:%d)\n", 
                gene.getGeneId(), gene.getName(), gene.getMol(), gene.getMid());
        }
        
        // 输出最后20个基因的信息用于调试
        System.out.println("\nLast 20 genes with their IDs:");
        int start = Math.max(0, allGenes.size() - 20);
        for (int i = start; i < allGenes.size(); i++) {
            Gene gene = allGenes.get(i);
            System.out.printf("%d: %s (%s:%d)\n", 
                gene.getGeneId(), gene.getName(), gene.getMol(), gene.getMid());
        }
        
        // 检查一些特定的基因对之间的距离
        System.out.println("\nChecking some specific gene pair distances:");
        
        // 随机选择一些基因对进行测试
        Random rand = new Random(42); // 固定种子确保可重复
        for (int test = 0; test < 10; test++) {
            int i = rand.nextInt(allGenes.size());
            int j = rand.nextInt(allGenes.size());
            if (i != j) {
                Gene gene1 = allGenes.get(i);
                Gene gene2 = allGenes.get(j);
                int distance = Math.abs(gene1.getGeneId() - gene2.getGeneId());
                boolean sameChromosome = gene1.getMol().equals(gene2.getMol());
                
                System.out.printf("Distance between %s and %s: %d (same chr: %s)\n",
                    gene1.getName(), gene2.getName(), distance, sameChromosome);
                
                if (distance < 10 && sameChromosome) {
                    System.out.println("  -> This pair would be considered PROXIMAL");
                }
                if (distance == 1 && sameChromosome) {
                    System.out.println("  -> This pair would be considered TANDEM");
                }
            }
        }
    }
    
    static class Gene {
        private String name;
        private String mol;
        private int mid;
        private int geneId;
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getMol() { return mol; }
        public void setMol(String mol) { this.mol = mol; }
        
        public int getMid() { return mid; }
        public void setMid(int mid) { this.mid = mid; }
        
        public int getGeneId() { return geneId; }
        public void setGeneId(int geneId) { this.geneId = geneId; }
    }
}