package org.mcscanx.classifier;

import org.mcscanx.MCScanX;
import org.mcscanx.core.*;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;

public class DuplicateGeneClassifier {
    
    private SyntenyParameters params;
    private Map<String, Gene> geneMap;
    private List<BlastRecord> blastRecords;
    private List<Segment> segments;
    private Map<String, DuplicateType> geneClassification;
    
    public DuplicateGeneClassifier() {
        this.params = new SyntenyParameters();
        this.geneMap = new HashMap<>();
        this.blastRecords = new ArrayList<>();
        this.segments = new ArrayList<>();
        this.geneClassification = new HashMap<>();
    }
    
    public void classify(String prefix) throws IOException {
        System.out.println("Duplicate Gene Classifier - Java Implementation");
        
        MCScanX mcscanx = new MCScanX();
        mcscanx.setParameters(params);
        mcscanx.setPairwiseOnly(true);
        mcscanx.run(prefix);
        
        try {
            java.lang.reflect.Field geneMapField = mcscanx.getClass().getDeclaredField("geneMap");
            geneMapField.setAccessible(true);
            this.geneMap = (Map<String, Gene>) geneMapField.get(mcscanx);
            
            java.lang.reflect.Field blastRecordsField = mcscanx.getClass().getDeclaredField("blastRecords");
            blastRecordsField.setAccessible(true);
            this.blastRecords = (List<BlastRecord>) blastRecordsField.get(mcscanx);
            
            this.segments = mcscanx.getSegments();
        } catch (Exception e) {
            throw new IOException("Failed to access MCScanX internal data", e);
        }
        
        performClassification();
        writeGeneTypeFile(prefix + ".gene_type");
        
        printStatistics();
    }
    
    private void performClassification() {
        // 关键修复：只使用原始C++算法，不使用其他自定义算法
        // 为基因分配连续的ID，用于计算相对距离
        assignGeneIds();
        
        // 使用原始C++算法的分类顺序和逻辑
        classifyGenesUsingOriginalAlgorithm();
    }
    
    private void assignGeneIds() {
        // 关键修复：精确复制C++程序在cmpt_duptype()开始时的基因ID分配
        // C++: i=0; geneSet::const_iterator it7=allg.begin(); for (; it7!=allg.end(); it7++) { (*it7)->gene_id=i; i++; }
        
        List<Gene> allGenes = new ArrayList<>(geneMap.values());
        allGenes.sort((g1, g2) -> {
            String mol1 = g1.getMol();
            String mol2 = g2.getMol();
            int mid1 = g1.getMid();
            int mid2 = g2.getMid();
            String name1 = g1.getName();
            String name2 = g2.getName();
            
            // 精确复制C++ geneCmp逻辑：bool operator() (const Gene_feat *a, const Gene_feat *b) const
            // return (a->mol == b->mol && a->mid < b->mid) || a->mol < b->mol || 
            //        (a->mol == b->mol && a->mid == b->mid && a->name.compare(b->name)<0);
            if (mol1.equals(mol2) && mid1 < mid2) return -1;
            if (mol1.equals(mol2) && mid1 > mid2) return 1;
            if (mol1.compareTo(mol2) < 0) return -1;
            if (mol1.compareTo(mol2) > 0) return 1;
            if (mol1.equals(mol2) && mid1 == mid2) {
                return name1.compareTo(name2);
            }
            return 0;
        });
        
        // C++: (*it7)->gene_id=i; i++;
        for (int i = 0; i < allGenes.size(); i++) {
            allGenes.get(i).setGeneId(i);
        }
    }
    
    private void classifyGenesUsingOriginalAlgorithm() {
        // 精确复制C++程序中的cmpt_duptype()函数逻辑
        
        // 步骤1：初始化所有基因的tandem值为0
        Map<String, Integer> geneTypes = new HashMap<>();
        for (String geneName : geneMap.keySet()) {
            geneTypes.put(geneName, 0);
        }
        
        // 步骤2：遍历所有BLAST匹配，实现与C++完全一致的逻辑
        for (BlastRecord record : blastRecords) {
            Gene gene1 = geneMap.get(record.getGene1());
            Gene gene2 = geneMap.get(record.getGene2());
            
            if (gene1 != null && gene2 != null) {
                // C++逻辑：if(gene_more[it8->second.gene_id].tandem<1) gene_more[it8->second.gene_id].tandem=1;
                if (geneTypes.get(gene1.getName()) < 1) {
                    geneTypes.put(gene1.getName(), 1);
                }
                if (geneTypes.get(gene2.getName()) < 1) {
                    geneTypes.put(gene2.getName(), 1);
                }
                
                // C++逻辑：if (fabs(it8->second.gene_id-it9->second.gene_id)<N_PROXIMAL&&it8->second.mol==it9->second.mol)
                if (Math.abs(gene1.getGeneId() - gene2.getGeneId()) < params.getNProximal() && 
                    gene1.getMol().equals(gene2.getMol())) {
                    
                    // C++逻辑：if(gene_more[it8->second.gene_id].tandem<2) gene_more[it8->second.gene_id].tandem=2;
                    if (geneTypes.get(gene1.getName()) < 2) {
                        geneTypes.put(gene1.getName(), 2);
                    }
                    if (geneTypes.get(gene2.getName()) < 2) {
                        geneTypes.put(gene2.getName(), 2);
                    }
                    
                    // C++逻辑：if (fabs(it8->second.gene_id-it9->second.gene_id)==1)
                    if (Math.abs(gene1.getGeneId() - gene2.getGeneId()) == 1) {
                        geneTypes.put(gene1.getName(), 3);
                        geneTypes.put(gene2.getName(), 3);
                    }
                }
            }
        }
        
        // 步骤3：处理语法共线性块，设为4 (segmental) - 优先级最高
        // C++逻辑：gene_more[it8->second.gene_id].tandem=4; (无条件覆盖)
        for (Segment segment : segments) {
            for (int pairId : segment.getPairIds()) {
                BlastRecord record = findBlastRecordByPairId(pairId);
                if (record != null) {
                    geneTypes.put(record.getGene1(), 4);
                    geneTypes.put(record.getGene2(), 4);
                }
            }
        }
        
        // 转换为Java枚举类型
        for (Map.Entry<String, Integer> entry : geneTypes.entrySet()) {
            DuplicateType type = DuplicateType.fromCode(entry.getValue());
            geneClassification.put(entry.getKey(), type);
        }
    }
    
    private void initializeAllAsSingletons() {
        for (String geneName : geneMap.keySet()) {
            geneClassification.put(geneName, DuplicateType.SINGLETON);
        }
    }
    
    private void classifyTandemGenes() {
        Map<String, List<Gene>> chromosomeGenes = groupGenesByChromosome();
        
        for (List<Gene> chrGenes : chromosomeGenes.values()) {
            chrGenes.sort(Comparator.comparingInt(Gene::getMid));
            
            Set<String> tandemClusters = findTandemClusters(chrGenes);
            
            for (String geneName : tandemClusters) {
                geneClassification.put(geneName, DuplicateType.TANDEM);
            }
        }
    }
    
    private Set<String> findTandemClusters(List<Gene> chrGenes) {
        Set<String> tandemGenes = new HashSet<>();
        Map<String, Set<String>> blastPairs = createBlastPairMap();
        
        for (int i = 0; i < chrGenes.size(); i++) {
            Gene gene1 = chrGenes.get(i);
            
            for (int j = i + 1; j < chrGenes.size() && j <= i + 10; j++) {
                Gene gene2 = chrGenes.get(j);
                
                if (hasBlastMatch(gene1.getName(), gene2.getName(), blastPairs)) {
                    tandemGenes.add(gene1.getName());
                    tandemGenes.add(gene2.getName());
                }
            }
        }
        
        return tandemGenes;
    }
    
    private void classifySegmentalGenes() {
        Set<String> segmentalGenes = new HashSet<>();
        
        for (Segment segment : segments) {
            for (int pairId : segment.getPairIds()) {
                BlastRecord record = findBlastRecordByPairId(pairId);
                if (record != null) {
                    segmentalGenes.add(record.getGene1());
                    segmentalGenes.add(record.getGene2());
                }
            }
        }
        
        for (String geneName : segmentalGenes) {
            if (geneClassification.get(geneName) == DuplicateType.SINGLETON) {
                geneClassification.put(geneName, DuplicateType.SEGMENTAL);
            }
        }
    }
    
    private void classifyProximalGenes() {
        Map<String, List<Gene>> chromosomeGenes = groupGenesByChromosome();
        Map<String, Set<String>> blastPairs = createBlastPairMap();
        
        for (List<Gene> chrGenes : chromosomeGenes.values()) {
            chrGenes.sort(Comparator.comparingInt(Gene::getMid));
            
            for (int i = 0; i < chrGenes.size(); i++) {
                Gene gene1 = chrGenes.get(i);
                
                if (geneClassification.get(gene1.getName()) != DuplicateType.SINGLETON) {
                    continue;
                }
                
                for (int j = i + 1; j < chrGenes.size() && j <= i + params.getNProximal(); j++) {
                    Gene gene2 = chrGenes.get(j);
                    
                    if (geneClassification.get(gene2.getName()) != DuplicateType.SINGLETON) {
                        continue;
                    }
                    
                    if (hasBlastMatch(gene1.getName(), gene2.getName(), blastPairs)) {
                        geneClassification.put(gene1.getName(), DuplicateType.PROXIMAL);
                        geneClassification.put(gene2.getName(), DuplicateType.PROXIMAL);
                    }
                }
            }
        }
    }
    
    private void classifyRemainingAsDispersed() {
        Set<String> duplicatedGenes = new HashSet<>();
        
        for (BlastRecord record : blastRecords) {
            duplicatedGenes.add(record.getGene1());
            duplicatedGenes.add(record.getGene2());
        }
        
        for (String geneName : duplicatedGenes) {
            if (geneClassification.get(geneName) == DuplicateType.SINGLETON) {
                geneClassification.put(geneName, DuplicateType.DISPERSED);
            }
        }
    }
    
    private Map<String, List<Gene>> groupGenesByChromosome() {
        Map<String, List<Gene>> chromosomeGenes = new HashMap<>();
        
        for (Gene gene : geneMap.values()) {
            chromosomeGenes.computeIfAbsent(gene.getMol(), k -> new ArrayList<>()).add(gene);
        }
        
        return chromosomeGenes;
    }
    
    private Map<String, Set<String>> createBlastPairMap() {
        Map<String, Set<String>> blastPairs = new HashMap<>();
        
        for (BlastRecord record : blastRecords) {
            blastPairs.computeIfAbsent(record.getGene1(), k -> new HashSet<>()).add(record.getGene2());
            blastPairs.computeIfAbsent(record.getGene2(), k -> new HashSet<>()).add(record.getGene1());
        }
        
        return blastPairs;
    }
    
    private boolean hasBlastMatch(String gene1, String gene2, Map<String, Set<String>> blastPairs) {
        Set<String> partners = blastPairs.get(gene1);
        return partners != null && partners.contains(gene2);
    }
    
    // 优化：使用HashMap缓存PairId到BlastRecord的映射
    private Map<Integer, BlastRecord> blastRecordCache = new HashMap<>();
    
    private BlastRecord findBlastRecordByPairId(int pairId) {
        if (blastRecordCache.isEmpty()) {
            // 构建缓存
            for (BlastRecord record : blastRecords) {
                blastRecordCache.put(record.getPairId(), record);
            }
        }
        return blastRecordCache.get(pairId);
    }
    
    private void writeGeneTypeFile(String filename) throws IOException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            writer.println("Gene\tgene_type");
            
            List<String> sortedGenes = new ArrayList<>(geneMap.keySet());
            Collections.sort(sortedGenes);
            
            for (String geneName : sortedGenes) {
                DuplicateType type = geneClassification.get(geneName);
                writer.printf("%s\t%d%n", geneName, type.getCode());
            }
        }
        
        System.out.println("Gene type classification written to: " + filename);
    }
    
    private void printStatistics() {
        Map<DuplicateType, Integer> counts = new HashMap<>();
        
        for (DuplicateType type : DuplicateType.values()) {
            counts.put(type, 0);
        }
        
        for (DuplicateType type : geneClassification.values()) {
            counts.put(type, counts.get(type) + 1);
        }
        
        System.out.println("\nGene Classification Statistics:");
        System.out.println("===============================");
        
        int total = geneClassification.size();
        for (DuplicateType type : DuplicateType.values()) {
            int count = counts.get(type);
            double percentage = (count * 100.0) / total;
            System.out.printf("%-10s: %6d (%5.1f%%)%n", type.getDescription(), count, percentage);
        }
        
        System.out.printf("%-10s: %6d%n", "Total", total);
    }
    
    public void setParameters(SyntenyParameters params) {
        this.params = params;
    }
    
    public Map<String, DuplicateType> getGeneClassification() {
        return geneClassification;
    }
    
    public static void main(String[] args) {
        if (args.length == 0) {
            printHelp();
            return;
        }
        
        DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
        SyntenyParameters params = new SyntenyParameters();
        
        String prefix = args[0];
        
        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("-h")) {
                printHelp();
                return;
            } else if (arg.equals("-k") && i + 1 < args.length) {
                params.setMatchScore(Integer.parseInt(args[++i]));
            } else if (arg.equals("-g") && i + 1 < args.length) {
                params.setGapPenalty(Integer.parseInt(args[++i]));
            } else if (arg.equals("-s") && i + 1 < args.length) {
                params.setMatchSize(Integer.parseInt(args[++i]));
            } else if (arg.equals("-e") && i + 1 < args.length) {
                params.setEValue(Double.parseDouble(args[++i]));
            } else if (arg.equals("-m") && i + 1 < args.length) {
                params.setMaxGaps(Integer.parseInt(args[++i]));
            } else if (arg.equals("-n") && i + 1 < args.length) {
                params.setNProximal(Integer.parseInt(args[++i]));
            }
        }
        
        classifier.setParameters(params);
        
        try {
            classifier.classify(prefix);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void printHelp() {
        System.out.println("Duplicate Gene Classifier - Java Implementation");
        System.out.println();
        System.out.println("Usage: java -cp . org.mcscanx.classifier.DuplicateGeneClassifier prefix_fn [options]");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  -k MATCH_SCORE    final score=MATCH_SCORE+NUM_GAPS*GAP_PENALTY (default: 50)");
        System.out.println("  -g GAP_PENALTY    gap penalty (default: -1)");
        System.out.println("  -s MATCH_SIZE     number of genes required to call synteny (default: 5)");
        System.out.println("  -e E_VALUE        alignment significance (default: 1e-05)");
        System.out.println("  -m MAX_GAPS       maximum gaps allowed (default: 20)");
        System.out.println("  -n N_PROXIMAL     maximum distance (# of genes) to call proximal (default: 10)");
        System.out.println("  -h                print this help");
        System.out.println();
        System.out.println("Output:");
        System.out.println("  0 = singleton, 1 = dispersed, 2 = proximal, 3 = tandem, 4 = segmental");
    }
}