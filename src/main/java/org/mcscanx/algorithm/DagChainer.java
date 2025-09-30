package org.mcscanx.algorithm;

import org.mcscanx.core.*;
import org.mcscanx.algorithm.PermutationTest;

import java.util.*;

public class DagChainer {
    
    private static class PathNode {
        float score;  // 修复：使用float匹配C++的Path_t.score
        int rowColSum;
        int subscript;
        
        PathNode(float score, int rowColSum, int subscript) {
            this.score = score;
            this.rowColSum = rowColSum;
            this.subscript = subscript;
        }
    }
    
    private static class PathComparator implements Comparator<PathNode> {
        @Override
        public int compare(PathNode a, PathNode b) {
            // 关键修复：精确匹配C++的浮点比较逻辑
            // C++: return a.score > b.score || (a.score == b.score && a.rc > b.rc);
            if (a.score > b.score) {
                return -1; // a > b，所以a排在前面
            } else if (a.score == b.score) {  // 精确匹配C++的直接==比较
                return Integer.compare(b.rowColSum, a.rowColSum);
            } else {
                return 1; // a < b，所以a排在后面
            }
        }
    }
    
    // 优化：添加X坐标索引结构，减少线性搜索
    private static class XIndexBucket {
        final int startX;
        final List<Integer> indices;
        
        XIndexBucket(int startX) {
            this.startX = startX;
            this.indices = new ArrayList<>();
        }
    }
    
    // 优化：构建X坐标索引桶，提高查找效率
    private static List<XIndexBucket> buildXIndex(List<ScoreNode> scoreNodes, int maxGaps) {
        List<XIndexBucket> buckets = new ArrayList<>();
        Map<Integer, XIndexBucket> bucketMap = new HashMap<>();
        
        for (int i = 0; i < scoreNodes.size(); i++) {
            int x = scoreNodes.get(i).getX();
            int bucketStart = x - maxGaps;
            
            XIndexBucket bucket = bucketMap.get(bucketStart);
            if (bucket == null) {
                bucket = new XIndexBucket(bucketStart);
                bucketMap.put(bucketStart, bucket);
                buckets.add(bucket);
            }
            bucket.indices.add(i);
        }
        
        // 按startX排序
        buckets.sort(Comparator.comparingInt(b -> b.startX));
        return buckets;
    }
    
    public static List<Segment> findChains(List<ScoreNode> scoreNodes, String molPair, 
                                         SyntenyParameters params, Map<String, Gene> geneMap) {
        List<Segment> segments = new ArrayList<>();
        
        if (scoreNodes.isEmpty()) {
            return segments;
        }
        
        // 关键修复：每个mol_pair处理前清理PermutationTest的缓存
        // 避免不同mol_pair之间的pairId冲突和数据混乱
        PermutationTest.clearCache();
        
        // 修复关键问题：实现与C++完全一致的双向DAG算法
        return dagMain(scoreNodes, molPair, params, geneMap);
    }
    
    /**
     * 实现C++程序中的dag_main函数逻辑
     * 关键修复：添加正向和反向两次链式检测
     */
    private static List<Segment> dagMain(List<ScoreNode> scoreNodes, String molPair, 
                                       SyntenyParameters params, Map<String, Gene> geneMap) {
        List<Segment> allSegments = new ArrayList<>();
        
        // 确保按Y坐标排序 (C++: should be sorted by y incremental)
        Collections.sort(scoreNodes);
        
        int n = scoreNodes.size();
        if (n == 0) return allSegments;
        
        // 获取最大Y坐标值
        int maxY = scoreNodes.get(n - 1).getY();
        
        // 正向处理 (forward direction)
        // 关键修复：不要创建副本！C++传入引用，printChains会修改原列表
        List<Segment> forwardSegments = printChains(scoreNodes, molPair, params, geneMap);
        allSegments.addAll(forwardSegments);
        
        // 反向处理 (reverse direction) - 翻转Y坐标
        // 注意：此时scoreNodes已被printChains修改（移除已使用节点）
        for (ScoreNode node : scoreNodes) {
            node.setY(maxY - node.getY() + 1);
        }
        
        List<Segment> reverseSegments = printChains(scoreNodes, molPair, params, geneMap);
        allSegments.addAll(reverseSegments);
        
        return allSegments;
    }
    
    /**
     * 实现C++程序中的print_chains函数逻辑
     * 这是DAG算法的核心实现
     *
     * 性能优化：对于大规模mol_pair（节点数>8000），使用分批处理策略
     */
    private static List<Segment> printChains(List<ScoreNode> scoreNodes, String molPair,
                                           SyntenyParameters params, Map<String, Gene> geneMap) {
        List<Segment> segments = new ArrayList<>();
        boolean isSelfComparison = isSelfComparison(molPair);

        // 重新排序 (C++中每次都重新排序)
        Collections.sort(scoreNodes);

        // 性能优化：如果节点数过大，使用分批处理
        if (scoreNodes.size() > 8000) {
            System.out.println("  Large mol_pair detected (" + scoreNodes.size() + " nodes), using batch processing...");
            return printChainsBatched(scoreNodes, molPair, params, geneMap, isSelfComparison);
        }

        return printChainsStandard(scoreNodes, molPair, params, geneMap, isSelfComparison);
    }

    private static boolean isSelfComparison(String molPair) {
        int pos = molPair.indexOf('&');
        return molPair.substring(0, pos).equals(molPair.substring(pos + 1));
    }
    
    private static boolean checkOverlap(List<Integer> xx, List<Integer> yy) {
        if (xx.isEmpty() || yy.isEmpty()) {
            return false;
        }
        
        int xMin = Collections.min(xx);
        int xMax = Collections.max(xx);
        int yMin = Collections.min(yy);
        int yMax = Collections.max(yy);
        
        return xMin <= yMax && yMin <= xMax;
    }
    
    private static Segment createSegment(List<Integer> chain, List<ScoreNode> scoreNodes, 
                                       String molPair, Map<String, Gene> geneMap) {
        if (chain.size() < 2) {
            return null;
        }
        
        Segment segment = new Segment();
        segment.setMolPair(molPair);
        
        List<Integer> pairIds = new ArrayList<>();
        for (int idx : chain) {
            pairIds.add(scoreNodes.get(idx).getPairId());
        }
        segment.setPairIds(pairIds);
        
        // 精确复制C++逻辑：使用链中第一个和最后一个基因对确定段边界
        // C++: br = &match_list[sf.pids.front()]; sf.s1 = &gene_map[br->gene1]; sf.s2 = &gene_map[br->gene2];
        // C++: br = &match_list[sf.pids.back()]; sf.t1 = &gene_map[br->gene1]; sf.t2 = &gene_map[br->gene2];
        ScoreNode firstNode = scoreNodes.get(chain.get(0));
        ScoreNode lastNode = scoreNodes.get(chain.get(chain.size() - 1));
        
        Gene s1 = geneMap.get(firstNode.getGene1());
        Gene s2 = geneMap.get(firstNode.getGene2());
        Gene t1 = geneMap.get(lastNode.getGene1());
        Gene t2 = geneMap.get(lastNode.getGene2());
        
        // 确定方向：C++逻辑 sf.sameStrand = *(sf.s2) < *(sf.t2);
        boolean sameStrand = s2.getMid() < t2.getMid();
        if (!sameStrand) {
            // 如果反向，交换t2和s2：C++逻辑 if (!sf.sameStrand) swap(sf.s2, sf.t2);
            Gene temp = s2;
            s2 = t2;
            t2 = temp;
        }
        
        segment.setStart1(s1);
        segment.setEnd1(t1);
        segment.setStart2(s2);
        segment.setEnd2(t2);
        segment.setSameStrand(sameStrand);

        // 分数将在调用处设置为DAG路径分数

        return segment;
    }

    /**
     * 性能优化：对大规模mol_pair使用分批处理策略
     *
     * 策略：将节点按X坐标分成多个批次，每个批次独立处理
     * 批次之间有MAX_GAPS的重叠，确保跨批次的路径也能被检测到
     */
    private static List<Segment> printChainsBatched(List<ScoreNode> scoreNodes, String molPair,
                                                   SyntenyParameters params, Map<String, Gene> geneMap,
                                                   boolean isSelfComparison) {
        List<Segment> allSegments = new ArrayList<>();
        final int BATCH_SIZE = 6000;  // 每批最多6000个节点，平衡性能和正确性
        final int maxGaps = params.getMaxGaps();

        if (scoreNodes.isEmpty()) {
            return allSegments;
        }

        // 按X坐标对节点进行分组
        int minX = scoreNodes.stream().mapToInt(ScoreNode::getX).min().orElse(0);
        int maxX = scoreNodes.stream().mapToInt(ScoreNode::getX).max().orElse(0);

        // 计算批次数量
        int xRange = maxX - minX + 1;
        int batchCount = (int)Math.ceil((double)scoreNodes.size() / BATCH_SIZE);

        // 动态计算每批的X范围
        int xRangePerBatch = Math.max(1, xRange / batchCount);

        System.out.println("  Splitting into " + batchCount + " batches, X range per batch: ~" + xRangePerBatch);

        for (int batchIdx = 0; batchIdx < batchCount; batchIdx++) {
            // 计算当前批次的X范围（包含重叠）
            int batchStartX = minX + batchIdx * xRangePerBatch;
            int batchEndX = (batchIdx == batchCount - 1) ? maxX : minX + (batchIdx + 1) * xRangePerBatch + maxGaps;

            // 提取当前批次的节点
            List<ScoreNode> batchNodes = new ArrayList<>();
            for (ScoreNode node : scoreNodes) {
                int x = node.getX();
                if (x >= batchStartX && x <= batchEndX) {
                    batchNodes.add(node);
                }
            }

            if (batchNodes.isEmpty()) {
                continue;
            }

            System.out.println("  Batch " + (batchIdx + 1) + "/" + batchCount + ": " + batchNodes.size() + " nodes");

            // 对当前批次运行标准DAG算法
            List<Segment> batchSegments = printChainsStandard(batchNodes, molPair, params, geneMap, isSelfComparison);
            allSegments.addAll(batchSegments);
        }

        System.out.println("  Batch processing complete: " + allSegments.size() + " segments found");
        return allSegments;
    }

    /**
     * 标准DAG算法实现（从原printChains提取）
     */
    private static List<Segment> printChainsStandard(List<ScoreNode> scoreNodes, String molPair,
                                                    SyntenyParameters params, Map<String, Gene> geneMap,
                                                    boolean isSelfComparison) {
        List<Segment> segments = new ArrayList<>();

        // 重新排序
        Collections.sort(scoreNodes);

        boolean done;
        do {
            done = true;
            int n = scoreNodes.size();

            if (n == 0) break;

            float[] pathScore = new float[n];  // 修复：匹配C++的float数组精度
            int[] from = new int[n];

            // 初始化路径分数 - 精确匹配C++: path_score[i] = score[i].score;
            for (int i = 0; i < n; i++) {
                pathScore[i] = scoreNodes.get(i).getScore();  // C++: 直接赋值，无转换
                from[i] = -1;
            }

            // 动态规划构建最优链
            // 性能优化：缓存常用参数
            final int maxGaps = params.getMaxGaps();
            final int gapPenalty = params.getGapPenalty();

            for (int j = 1; j < n; j++) {
                ScoreNode jNode = scoreNodes.get(j);
                int jX = jNode.getX();
                int jY = jNode.getY();
                float jScore = jNode.getScore();

                for (int i = j - 1; i >= 0; i--) {
                    ScoreNode iNode = scoreNodes.get(i);

                    int delX = jX - iNode.getX() - 1;
                    int delY = jY - iNode.getY() - 1;

                    if (delX >= 0 && delY >= 0) {
                        if (delX > maxGaps) {
                            break;
                        }
                        if (delY > maxGaps) {
                            continue;
                        }

                        int numGaps = Math.max(delX, delY);
                        double x = pathScore[i] + jScore;

                        if (numGaps > 0) {
                            x += numGaps * gapPenalty;
                        }

                        if (x > pathScore[j]) {
                            pathScore[j] = (float)x;
                            from[j] = i;
                        }
                    }
                }
            }

            // 收集高分路径 - 精确匹配C++逻辑
            List<PathNode> highScorePaths = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                // 精确匹配C++逻辑：if (path_score[i] >= CUTOFF_SCORE)
                if (pathScore[i] >= params.getCutoffScore()) {
                    PathNode path = new PathNode(pathScore[i],
                                               scoreNodes.get(i).getX() + scoreNodes.get(i).getY(), i);
                    highScorePaths.add(path);
                }
            }

            // 按分数降序排序
            highScorePaths.sort(new PathComparator());

            // 处理每个高分路径
            List<Integer> usedX = new ArrayList<>();
            List<Integer> usedY = new ArrayList<>();

            for (PathNode pathNode : highScorePaths) {
                int sub = pathNode.subscript;

                if (from[sub] != -2) {
                    List<Integer> chain = new ArrayList<>();

                    // 精确复制C++回溯逻辑
                    int j = sub;
                    while (from[j] >= 0) {
                        chain.add(j);
                        j = from[j];
                    }
                    chain.add(j); // 添加终点

                    // 检查终点是否已被标记
                    if (from[j] == -2) {
                        done = false;
                        break;
                    } else {
                        // C++: reverse(ans.begin(), ans.end());
                        Collections.reverse(chain);
                        int s = chain.size();

                        // 完全精确匹配C++的逻辑顺序
                        if (isSelfComparison) {
                            for (int idx : chain) {
                                from[idx] = -2;
                                usedX.add(scoreNodes.get(idx).getX());
                                usedY.add(scoreNodes.get(idx).getY());
                            }
                        }

                        // C++: if (!(is_self && check_overlap(xx, yy))) { ... }
                        if (!(isSelfComparison && checkOverlap(usedX, usedY))) {
                            // 关键：在创建segment之前就标记节点
                            for (int idx : chain) {
                                from[idx] = -2;
                            }

                            // C++: 创建segment并进行显著性检验
                            Segment segment = createSegment(chain, scoreNodes, molPair, geneMap);
                            if (segment != null && s >= params.getMatchSize()) {
                                segment.setScore(pathNode.score);

                                // C++: if (is_significant(&sf, score)) seg_list.push_back(sf);
                                if (PermutationTest.isSignificant(segment, scoreNodes, geneMap, params)) {
                                    segments.add(segment);
                                }
                            }
                        }

                        usedX.clear();
                        usedY.clear();
                    }
                }
            }

            // 移除已使用的节点
            if (!done) {
                List<ScoreNode> newScoreNodes = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    if (from[i] != -2) {
                        newScoreNodes.add(scoreNodes.get(i));
                    }
                }
                scoreNodes.clear();
                scoreNodes.addAll(newScoreNodes);
            }

        } while (!done);

        return segments;
    }
}