package org.mcscanx.algorithm;

import org.mcscanx.core.*;
import org.mcscanx.algorithm.PermutationTest;

import java.util.*;

public class DagChainer {

    private static final int SORT_THRESHOLD = 16;

    private static class PathNode {
        float score;  // Fix: Use float to match C++ Path_t.score
        int rowColSum;
        int subscript;
        
        PathNode(float score, int rowColSum, int subscript) {
            this.score = score;
            this.rowColSum = rowColSum;
            this.subscript = subscript;
        }
    }
    
    private static boolean pathLessThan(PathNode left, PathNode right) {
        if (left.score != right.score) {
            return left.score > right.score;
        }
        return left.rowColSum > right.rowColSum;
    }
    
    // Optimization: Add X coordinate index structure, reduce linear search
    private static class XIndexBucket {
        final int startX;
        final List<Integer> indices;
        
        XIndexBucket(int startX) {
            this.startX = startX;
            this.indices = new ArrayList<>();
        }
    }
    
    // Optimization: Build X coordinate index buckets, improve search efficiency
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
        
        // Sort by startX
        buckets.sort(Comparator.comparingInt(b -> b.startX));
        return buckets;
    }
    
    public static List<Segment> findChains(List<ScoreNode> scoreNodes, String molPair, 
                                         SyntenyParameters params, Map<String, Gene> geneMap) {
        List<Segment> segments = new ArrayList<>();
        
        if (scoreNodes.isEmpty()) {
            return segments;
        }
        
        // Key fix: Clear PermutationTest cache before processing each mol_pair
        // Avoid pairId conflicts and data confusion between different mol_pairs
        PermutationTest.clearCache();
        
        // Fix key issue: Implement bidirectional DAG algorithm fully consistent with C++
        return dagMain(scoreNodes, molPair, params, geneMap);
    }
    
    /**
     * Implement dag_main function logic from C++ program
     * Key fix: Add forward and reverse chain detection
     */
    private static List<Segment> dagMain(List<ScoreNode> scoreNodes, String molPair, 
                                       SyntenyParameters params, Map<String, Gene> geneMap) {
        List<Segment> allSegments = new ArrayList<>();
        
        int n = scoreNodes.size();
        if (n == 0) return allSegments;
        
        // C++ dag_main() relies on the y-sorted order left by filter_matches_y().
        int maxY = scoreNodes.get(n - 1).getY();
        
        // Forward processing (forward direction)
        // Key fix: Don't create copies! C++ passes by reference, printChains modifies original list
        List<Segment> forwardSegments = printChains(scoreNodes, molPair, params, geneMap);
        allSegments.addAll(forwardSegments);
        
        // Reverse processing (reverse direction) - flip Y coordinates
        // Note: scoreNodes has been modified by printChains at this point (removed used nodes)
        for (ScoreNode node : scoreNodes) {
            node.setY(maxY - node.getY() + 1);
        }
        
        List<Segment> reverseSegments = printChains(scoreNodes, molPair, params, geneMap);
        allSegments.addAll(reverseSegments);
        
        return allSegments;
    }
    
    /**
     * Implement print_chains function logic from C++ program
     * This is the core implementation of the DAG algorithm
     *
     * Performance optimization: For large mol_pairs (>8000 nodes), use batch processing strategy
     */
    private static List<Segment> printChains(List<ScoreNode> scoreNodes, String molPair,
                                           SyntenyParameters params, Map<String, Gene> geneMap) {
        List<Segment> segments = new ArrayList<>();
        boolean isSelfComparison = isSelfComparison(molPair);

        // Re-sort (C++ re-sorts every time)
        Collections.sort(scoreNodes);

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
        
        // Precisely copy C++ logic: Use first and last gene pairs in chain to determine segment boundaries
        // C++: br = &match_list[sf.pids.front()]; sf.s1 = &gene_map[br->gene1]; sf.s2 = &gene_map[br->gene2];
        // C++: br = &match_list[sf.pids.back()]; sf.t1 = &gene_map[br->gene1]; sf.t2 = &gene_map[br->gene2];
        ScoreNode firstNode = scoreNodes.get(chain.get(0));
        ScoreNode lastNode = scoreNodes.get(chain.get(chain.size() - 1));
        
        Gene s1 = geneMap.get(firstNode.getGene1());
        Gene s2 = geneMap.get(firstNode.getGene2());
        Gene t1 = geneMap.get(lastNode.getGene1());
        Gene t2 = geneMap.get(lastNode.getGene2());
        
        // Determine direction: C++ logic sf.sameStrand = *(sf.s2) < *(sf.t2);
        boolean sameStrand = s2.getMid() < t2.getMid();
        if (!sameStrand) {
            // If reverse, swap t2 and s2: C++ logic if (!sf.sameStrand) swap(sf.s2, sf.t2);
            Gene temp = s2;
            s2 = t2;
            t2 = temp;
        }
        
        segment.setStart1(s1);
        segment.setEnd1(t1);
        segment.setStart2(s2);
        segment.setEnd2(t2);
        segment.setSameStrand(sameStrand);

        // Score will be set to DAG path score at call site

        return segment;
    }

    private static List<Segment> printChainsStandard(List<ScoreNode> scoreNodes, String molPair,
                                                    SyntenyParameters params, Map<String, Gene> geneMap,
                                                    boolean isSelfComparison) {
        List<Segment> segments = new ArrayList<>();

        // Re-sort
        Collections.sort(scoreNodes);

        boolean done;
        do {
            done = true;
            int n = scoreNodes.size();

            if (n == 0) break;

            float[] pathScore = new float[n];  // Fix: Match C++ float array precision
            int[] from = new int[n];

            // Initialize path scores - precisely match C++: path_score[i] = score[i].score;
            for (int i = 0; i < n; i++) {
                pathScore[i] = scoreNodes.get(i).getScore();  // C++: Direct assignment, no conversion
                from[i] = -1;
            }

            // Dynamic programming to build optimal chains
            // Performance optimization: Cache frequently used parameters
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

            // Collect high-scoring paths - precisely match C++ logic
            List<PathNode> highScorePaths = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                // Precisely match C++ logic: if (path_score[i] >= CUTOFF_SCORE)
                if (pathScore[i] >= params.getCutoffScore()) {
                    PathNode path = new PathNode(pathScore[i],
                                               scoreNodes.get(i).getX() + scoreNodes.get(i).getY(), i);
                    highScorePaths.add(path);
                }
            }

            // Match the original libstdc++ std::sort ordering for equivalent keys.
            sortHighScorePathsLikeCpp(highScorePaths);

            // Process each high-scoring path
            List<Integer> usedX = new ArrayList<>();
            List<Integer> usedY = new ArrayList<>();

            for (PathNode pathNode : highScorePaths) {
                int sub = pathNode.subscript;

                if (from[sub] != -2) {
                    List<Integer> chain = new ArrayList<>();

                    // Precisely copy C++ backtracking logic
                    int j = sub;
                    while (from[j] >= 0) {
                        chain.add(j);
                        j = from[j];
                    }
                    chain.add(j); // Add endpoint

                    // Check if endpoint is already marked
                    if (from[j] == -2) {
                        done = false;
                        break;
                    } else {
                        // C++: reverse(ans.begin(), ans.end());
                        Collections.reverse(chain);
                        int s = chain.size();

                        // Completely precisely match C++ logic order
                        if (isSelfComparison) {
                            for (int idx : chain) {
                                from[idx] = -2;
                                usedX.add(scoreNodes.get(idx).getX());
                                usedY.add(scoreNodes.get(idx).getY());
                            }
                        }

                        // C++: if (!(is_self && check_overlap(xx, yy))) { ... }
                        if (!(isSelfComparison && checkOverlap(usedX, usedY))) {
                            // Key: Mark nodes before creating segment
                            for (int idx : chain) {
                                from[idx] = -2;
                            }

                            // C++: Create segment and perform significance test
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

            // Remove used nodes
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

    private static void sortHighScorePathsLikeCpp(List<PathNode> paths) {
        PathNode[] array = paths.toArray(new PathNode[0]);
        if (array.length > 1) {
            introsortLoop(array, 0, array.length, 2 * floorLog2(array.length));
            finalInsertionSort(array, 0, array.length);
        }
        for (int i = 0; i < array.length; i++) {
            paths.set(i, array[i]);
        }
    }

    private static int floorLog2(int value) {
        return 31 - Integer.numberOfLeadingZeros(value);
    }

    private static void introsortLoop(PathNode[] array, int first, int last, int depthLimit) {
        while (last - first > SORT_THRESHOLD) {
            if (depthLimit == 0) {
                heapSort(array, first, last);
                return;
            }
            depthLimit--;
            int cut = unguardedPartitionPivot(array, first, last);
            introsortLoop(array, cut, last, depthLimit);
            last = cut;
        }
    }

    private static void finalInsertionSort(PathNode[] array, int first, int last) {
        if (last - first > SORT_THRESHOLD) {
            insertionSort(array, first, first + SORT_THRESHOLD);
            unguardedInsertionSort(array, first + SORT_THRESHOLD, last, first);
        } else {
            insertionSort(array, first, last);
        }
    }

    private static void insertionSort(PathNode[] array, int first, int last) {
        if (first == last) {
            return;
        }

        for (int i = first + 1; i < last; i++) {
            if (pathLessThan(array[i], array[first])) {
                PathNode value = array[i];
                System.arraycopy(array, first, array, first + 1, i - first);
                array[first] = value;
            } else {
                unguardedLinearInsert(array, i, first);
            }
        }
    }

    private static void unguardedInsertionSort(PathNode[] array, int first, int last, int leftBound) {
        for (int i = first; i < last; i++) {
            unguardedLinearInsert(array, i, leftBound);
        }
    }

    private static void unguardedLinearInsert(PathNode[] array, int last, int leftBound) {
        PathNode value = array[last];
        int next = last - 1;
        while (next >= leftBound && pathLessThan(value, array[next])) {
            array[last] = array[next];
            last = next;
            next--;
        }
        array[last] = value;
    }

    private static int unguardedPartitionPivot(PathNode[] array, int first, int last) {
        int mid = first + (last - first) / 2;
        moveMedianToFirst(array, first, first + 1, mid, last - 1);
        return unguardedPartition(array, first + 1, last, first);
    }

    private static int unguardedPartition(PathNode[] array, int first, int last, int pivotIndex) {
        while (true) {
            while (pathLessThan(array[first], array[pivotIndex])) {
                first++;
            }
            last--;
            while (pathLessThan(array[pivotIndex], array[last])) {
                last--;
            }
            if (!(first < last)) {
                return first;
            }
            swap(array, first, last);
            first++;
        }
    }

    private static void moveMedianToFirst(PathNode[] array, int result, int a, int b, int c) {
        if (pathLessThan(array[a], array[b])) {
            if (pathLessThan(array[b], array[c])) {
                swap(array, result, b);
            } else if (pathLessThan(array[a], array[c])) {
                swap(array, result, c);
            } else {
                swap(array, result, a);
            }
        } else if (pathLessThan(array[a], array[c])) {
            swap(array, result, a);
        } else if (pathLessThan(array[b], array[c])) {
            swap(array, result, c);
        } else {
            swap(array, result, b);
        }
    }

    private static void heapSort(PathNode[] array, int first, int last) {
        int count = last - first;
        for (int start = first + (count - 2) / 2; start >= first; start--) {
            siftDown(array, start, first, last);
        }
        for (int end = last - 1; end > first; end--) {
            swap(array, first, end);
            siftDown(array, first, first, end);
        }
    }

    private static void siftDown(PathNode[] array, int root, int first, int last) {
        while (true) {
            int leftChild = first + ((root - first) * 2) + 1;
            if (leftChild >= last) {
                return;
            }

            int rightChild = leftChild + 1;
            int swapIndex = root;

            if (pathLessThan(array[leftChild], array[swapIndex])) {
                swapIndex = leftChild;
            }
            if (rightChild < last && pathLessThan(array[rightChild], array[swapIndex])) {
                swapIndex = rightChild;
            }
            if (swapIndex == root) {
                return;
            }

            swap(array, root, swapIndex);
            root = swapIndex;
        }
    }

    private static void swap(PathNode[] array, int left, int right) {
        PathNode temp = array[left];
        array[left] = array[right];
        array[right] = temp;
    }
}
