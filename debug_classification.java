import java.io.*;
import java.util.*;

// 调试基因分类逻辑的程序
public class debug_classification {
    public static void main(String[] args) throws IOException {
        System.out.println("Debugging gene classification logic...");
        
        // 读取基因数据
        String gffFile = "program/MCScanX-master/data/at.gff";
        String blastFile = "program/MCScanX-master/data/at.blast";
        
        Map<String, Gene> geneMap = loadGenes(gffFile);
        List<BlastRecord> blastRecords = loadBlastRecords(blastFile, geneMap);
        
        System.out.println("Loaded " + geneMap.size() + " genes");
        System.out.println("Loaded " + blastRecords.size() + " blast records");
        
        // 分配基因ID
        assignGeneIds(geneMap);
        
        // 执行分类逻辑 - 精确复制C++算法
        Map<String, Integer> geneTypes = classifyGenes(geneMap, blastRecords);
        
        // 统计结果
        int[] counts = new int[5];
        for (int type : geneTypes.values()) {
            counts[type]++;
        }
        
        System.out.println("\nClassification Results:");
        System.out.println("Singleton: " + counts[0]);
        System.out.println("Dispersed: " + counts[1]);
        System.out.println("Proximal:  " + counts[2]);
        System.out.println("Tandem:    " + counts[3]);
        System.out.println("Segmental: " + counts[4]);
        System.out.println("Total:     " + (counts[0]+counts[1]+counts[2]+counts[3]+counts[4]));
        
        // 分析一些特定的基因分类详情
        analyzeSpecificGenes(geneMap, blastRecords, geneTypes);
    }
    
    private static Map<String, Gene> loadGenes(String gffFile) throws IOException {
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
        
        return geneMap;
    }
    
    private static List<BlastRecord> loadBlastRecords(String blastFile, Map<String, Gene> geneMap) throws IOException {
        List<BlastRecord> records = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(blastFile))) {
            String line;
            int pairId = 0;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    String[] fields = line.split("\t");
                    if (fields.length >= 11) {
                        String gene1 = fields[0];
                        String gene2 = fields[1];
                        double evalue = Double.parseDouble(fields[10]);
                        
                        if (geneMap.containsKey(gene1) && geneMap.containsKey(gene2)) {
                            BlastRecord record = new BlastRecord();
                            record.setGene1(gene1);
                            record.setGene2(gene2);
                            record.setScore(evalue);
                            record.setPairId(pairId++);
                            
                            records.add(record);
                        }
                    }
                }
            }
        }
        
        return records;
    }
    
    private static void assignGeneIds(Map<String, Gene> geneMap) {
        List<Gene> allGenes = new ArrayList<>(geneMap.values());
        allGenes.sort((g1, g2) -> {
            String mol1 = g1.getMol();
            String mol2 = g2.getMol();
            int mid1 = g1.getMid();
            int mid2 = g2.getMid();
            String name1 = g1.getName();
            String name2 = g2.getName();
            
            if (mol1.equals(mol2) && mid1 < mid2) return -1;
            if (mol1.equals(mol2) && mid1 > mid2) return 1;
            if (mol1.compareTo(mol2) < 0) return -1;
            if (mol1.compareTo(mol2) > 0) return 1;
            if (mol1.equals(mol2) && mid1 == mid2) {
                return name1.compareTo(name2);
            }
            return 0;
        });
        
        for (int i = 0; i < allGenes.size(); i++) {
            allGenes.get(i).setGeneId(i);
        }
    }
    
    private static Map<String, Integer> classifyGenes(Map<String, Gene> geneMap, List<BlastRecord> blastRecords) {
        Map<String, Integer> geneTypes = new HashMap<>();
        
        // 步骤1：初始化所有基因为0（singleton）
        for (String geneName : geneMap.keySet()) {
            geneTypes.put(geneName, 0);
        }
        
        int proximalCount = 0;
        int tandemCount = 0;
        int dispersedUpgrades = 0;
        
        System.out.println("\nAnalyzing BLAST records...");
        
        // 步骤2：遍历所有BLAST匹配
        for (BlastRecord record : blastRecords) {
            Gene gene1 = geneMap.get(record.getGene1());
            Gene gene2 = geneMap.get(record.getGene2());
            
            if (gene1 != null && gene2 != null) {
                // 设为dispersed (1) 如果尚未设置
                if (geneTypes.get(gene1.getName()) < 1) {
                    geneTypes.put(gene1.getName(), 1);
                    dispersedUpgrades++;
                }
                if (geneTypes.get(gene2.getName()) < 1) {
                    geneTypes.put(gene2.getName(), 1);
                    dispersedUpgrades++;
                }
                
                // 检查proximal/tandem条件
                int distance = Math.abs(gene1.getGeneId() - gene2.getGeneId());
                boolean sameChromosome = gene1.getMol().equals(gene2.getMol());
                
                if (distance < 10 && sameChromosome) { // N_PROXIMAL = 10
                    // 设为proximal (2)
                    if (geneTypes.get(gene1.getName()) < 2) {
                        geneTypes.put(gene1.getName(), 2);
                        proximalCount++;
                    }
                    if (geneTypes.get(gene2.getName()) < 2) {
                        geneTypes.put(gene2.getName(), 2);
                        proximalCount++;
                    }
                    
                    // 检查tandem条件
                    if (distance == 1) {
                        geneTypes.put(gene1.getName(), 3);
                        geneTypes.put(gene2.getName(), 3);
                        tandemCount += 2;
                    }
                }
            }
        }
        
        System.out.println("Dispersed upgrades: " + dispersedUpgrades);
        System.out.println("Proximal assignments: " + proximalCount);
        System.out.println("Tandem assignments: " + tandemCount);
        
        return geneTypes;
    }
    
    private static void analyzeSpecificGenes(Map<String, Gene> geneMap, List<BlastRecord> blastRecords, Map<String, Integer> geneTypes) {
        System.out.println("\nAnalyzing specific gene pairs for debugging...");
        
        // 找到一些tandem基因对进行分析
        List<String> tandemGenes = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : geneTypes.entrySet()) {
            if (entry.getValue() == 3 && tandemGenes.size() < 10) {
                tandemGenes.add(entry.getKey());
            }
        }
        
        System.out.println("First 10 tandem genes:");
        for (String geneName : tandemGenes) {
            Gene gene = geneMap.get(geneName);
            System.out.printf("  %s: ID=%d, %s:%d\n", 
                geneName, gene.getGeneId(), gene.getMol(), gene.getMid());
        }
        
        // 找到一些proximal基因对进行分析
        List<String> proximalGenes = new ArrayList<>(); 
        for (Map.Entry<String, Integer> entry : geneTypes.entrySet()) {
            if (entry.getValue() == 2 && proximalGenes.size() < 10) {
                proximalGenes.add(entry.getKey());
            }
        }
        
        System.out.println("First 10 proximal genes:");
        for (String geneName : proximalGenes) {
            Gene gene = geneMap.get(geneName);
            System.out.printf("  %s: ID=%d, %s:%d\n", 
                geneName, gene.getGeneId(), gene.getMol(), gene.getMid());
        }
    }
    
    // 简化的Gene和BlastRecord类
    static class Gene {
        private String name, mol;
        private int mid, geneId;
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getMol() { return mol; }
        public void setMol(String mol) { this.mol = mol; }
        public int getMid() { return mid; }
        public void setMid(int mid) { this.mid = mid; }
        public int getGeneId() { return geneId; }
        public void setGeneId(int geneId) { this.geneId = geneId; }
    }
    
    static class BlastRecord {
        private String gene1, gene2;
        private double score;
        private int pairId;
        
        public String getGene1() { return gene1; }
        public void setGene1(String gene1) { this.gene1 = gene1; }
        public String getGene2() { return gene2; }
        public void setGene2(String gene2) { this.gene2 = gene2; }
        public double getScore() { return score; }
        public void setScore(double score) { this.score = score; }
        public int getPairId() { return pairId; }
        public void setPairId(int pairId) { this.pairId = pairId; }
    }
}