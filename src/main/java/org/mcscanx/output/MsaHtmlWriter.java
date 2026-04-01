package org.mcscanx.output;

import org.mcscanx.core.BlastRecord;
import org.mcscanx.core.Gene;
import org.mcscanx.core.Segment;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Java port of the HTML/tandem generation path implemented in the original msa.cc.
 */
public final class MsaHtmlWriter {

    private static final int SORT_THRESHOLD = 16;

    public static final class Result {
        private final GeneMore[] geneMore;
        private final List<String> tandemPairs;
        private final int maxLevel;

        private Result(GeneMore[] geneMore, List<String> tandemPairs, int maxLevel) {
            this.geneMore = geneMore;
            this.tandemPairs = tandemPairs;
            this.maxLevel = maxLevel;
        }

        public List<String> getTandemPairs() {
            return tandemPairs;
        }

        public int getMaxLevel() {
            return maxLevel;
        }

        public int getDepth(Gene gene) {
            return geneMore[gene.getGeneId()].depth;
        }

        public boolean isTandem(Gene gene) {
            return geneMore[gene.getGeneId()].tandem;
        }
    }

    private static final class GeneMore {
        int depth;
        boolean tandem;
    }

    private static final class Endpoint {
        private final Gene node;
        private final int index;
        private final boolean start;
        private final Gene end;

        private Endpoint(Gene node, int index, boolean start, Gene end) {
            this.node = node;
            this.index = index;
            this.start = start;
            this.end = end;
        }
    }

    private MsaHtmlWriter() {
    }

    public static Result build(List<Segment> segments,
                               List<Gene> sortedGenes,
                               Map<String, Gene> geneMap,
                               List<BlastRecord> blastRecords,
                               Map<Integer, BlastRecord> blastRecordById) {
        resetCursors(sortedGenes);

        List<Endpoint> endpoints = getEndpoints(segments);
        Map<String, Integer> geneOrder = buildGeneOrder(sortedGenes);
        int maxLevel = traverse(endpoints, segments, sortedGenes, geneMap, blastRecordById, geneOrder);

        GeneMore[] geneMore = new GeneMore[sortedGenes.size()];
        for (Gene gene : sortedGenes) {
            GeneMore more = new GeneMore();
            more.depth = computeDepth(gene);
            geneMore[gene.getGeneId()] = more;
        }

        List<String> tandemPairs = new ArrayList<>();
        for (BlastRecord record : blastRecords) {
            Gene gene1 = geneMap.get(record.getGene1());
            Gene gene2 = geneMap.get(record.getGene2());
            if (gene1 != null && gene2 != null
                    && gene1.getMol().equals(gene2.getMol())
                    && Math.abs(gene1.getGeneId() - gene2.getGeneId()) == 1) {
                geneMore[gene1.getGeneId()].tandem = true;
                geneMore[gene2.getGeneId()].tandem = true;
                tandemPairs.add(gene1.getName() + "," + gene2.getName());
            }
        }

        return new Result(geneMore, tandemPairs, maxLevel);
    }

    public static void writeHtml(String htmlDirectory,
                                 Result result,
                                 List<Gene> sortedGenes,
                                 Map<Integer, BlastRecord> blastRecordById) throws IOException {
        File htmlDir = new File(htmlDirectory);
        if (!htmlDir.exists() && !htmlDir.mkdirs()) {
            throw new IOException("Failed to create HTML directory: " + htmlDirectory);
        }

        PrintWriter writer = null;
        String previousMolecule = "";
        int chromosomeCount = 0;

        for (Gene gene : sortedGenes) {
            if (!gene.getMol().equals(previousMolecule)) {
                if (chromosomeCount > 0 && writer != null) {
                    writer.print("</table></html>");
                    writer.close();
                }

                File htmlFile = new File(htmlDir, gene.getMol() + ".html");
                writer = new PrintWriter(new FileWriter(htmlFile));
                writer.print("<html><table cellspacing='0' cellpadding='0' align='left'>");
                writer.print("<tr align='center'><td>Duplication depth</td><td>&nbsp;&nbsp;Reference chromosome</td><td align='left' colspan='");
                writer.print(2 * result.getMaxLevel());
                writer.print("'>&nbsp;&nbsp;Collinear blocks</td></tr>");
                writer.println();

                previousMolecule = gene.getMol();
                chromosomeCount++;
            }

            if (writer == null) {
                throw new IOException("Failed to initialize HTML writer for " + gene.getMol());
            }

            String color = result.isTandem(gene) ? "'#ee0000'" : "'#dddddd'";
            writer.print("<tr align='center'><td>");
            writer.print(result.getDepth(gene));
            writer.print("</td><td bgcolor=");
            writer.print(color);
            writer.print(">");
            writer.print(gene.getName());
            writer.print("</td>");

            List<Integer> cursor = gene.getCursor();
            for (int i = 0; i < cursor.size(); i++) {
                writer.print("<td>&nbsp;&nbsp;</td>");
                int value = cursor.get(i);
                if (value == 0) {
                    writer.print("<td>&nbsp;</td>");
                } else if (value == 1) {
                    writer.print("<td>|&nbsp;|</td>");
                } else if (value > 1) {
                    BlastRecord record = requireBlastRecord(blastRecordById, value - 2);
                    writer.print("<td bgcolor='#ffff99'>");
                    writer.print(record.getGene2());
                    writer.print("</td>");
                } else {
                    BlastRecord record = requireBlastRecord(blastRecordById, -value - 2);
                    writer.print("<td bgcolor='#ffff99'>");
                    writer.print(record.getGene1());
                    writer.print("</td>");
                }
            }

            for (int i = cursor.size(); i < result.getMaxLevel(); i++) {
                writer.print("<td>&nbsp;</td>");
            }
            writer.println("</tr>");
        }

        if (writer != null) {
            writer.println("<html><table>");
            writer.close();
        }
    }

    private static void resetCursors(List<Gene> sortedGenes) {
        for (Gene gene : sortedGenes) {
            gene.setCursor(new ArrayList<>());
        }
    }

    private static List<Endpoint> getEndpoints(List<Segment> segments) {
        List<Endpoint> endpoints = new ArrayList<>(segments.size() * 4);

        for (int i = 0; i < segments.size(); i++) {
            Segment segment = segments.get(i);

            endpoints.add(new Endpoint(segment.getStart1(), 2 * i, true, segment.getEnd1()));
            endpoints.add(new Endpoint(segment.getEnd1(), 2 * i, false, segment.getStart1()));
            endpoints.add(new Endpoint(segment.getStart2(), 2 * i + 1, true, segment.getEnd2()));
            endpoints.add(new Endpoint(segment.getEnd2(), 2 * i + 1, false, segment.getStart2()));
        }

        sortEndpointsLikeCpp(endpoints);
        return endpoints;
    }

    private static void sortEndpointsLikeCpp(List<Endpoint> endpoints) {
        Endpoint[] array = endpoints.toArray(new Endpoint[0]);
        if (array.length > 1) {
            introsortLoop(array, 0, array.length, 2 * floorLog2(array.length));
            finalInsertionSort(array, 0, array.length);
        }
        for (int i = 0; i < array.length; i++) {
            endpoints.set(i, array[i]);
        }
    }

    private static int floorLog2(int value) {
        return 31 - Integer.numberOfLeadingZeros(value);
    }

    private static boolean lessThan(Endpoint left, Endpoint right) {
        int molComparison = left.node.getMol().compareTo(right.node.getMol());
        if (molComparison != 0) {
            return molComparison < 0;
        }
        return left.node.getMid() < right.node.getMid();
    }

    private static void introsortLoop(Endpoint[] array, int first, int last, int depthLimit) {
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

    private static void finalInsertionSort(Endpoint[] array, int first, int last) {
        if (last - first > SORT_THRESHOLD) {
            insertionSort(array, first, first + SORT_THRESHOLD);
            unguardedInsertionSort(array, first + SORT_THRESHOLD, last, first);
        } else {
            insertionSort(array, first, last);
        }
    }

    private static void insertionSort(Endpoint[] array, int first, int last) {
        if (first == last) {
            return;
        }

        for (int i = first + 1; i < last; i++) {
            if (lessThan(array[i], array[first])) {
                Endpoint value = array[i];
                System.arraycopy(array, first, array, first + 1, i - first);
                array[first] = value;
            } else {
                unguardedLinearInsert(array, i, first);
            }
        }
    }

    private static void unguardedInsertionSort(Endpoint[] array, int first, int last, int leftBound) {
        for (int i = first; i < last; i++) {
            unguardedLinearInsert(array, i, leftBound);
        }
    }

    private static void unguardedLinearInsert(Endpoint[] array, int last, int leftBound) {
        Endpoint value = array[last];
        int next = last - 1;
        while (next >= leftBound && lessThan(value, array[next])) {
            array[last] = array[next];
            last = next;
            next--;
        }
        array[last] = value;
    }

    private static int unguardedPartitionPivot(Endpoint[] array, int first, int last) {
        int mid = first + (last - first) / 2;
        moveMedianToFirst(array, first, first + 1, mid, last - 1);
        return unguardedPartition(array, first + 1, last, first);
    }

    private static int unguardedPartition(Endpoint[] array, int first, int last, int pivotIndex) {
        while (true) {
            while (lessThan(array[first], array[pivotIndex])) {
                first++;
            }
            last--;
            while (lessThan(array[pivotIndex], array[last])) {
                last--;
            }
            if (!(first < last)) {
                return first;
            }
            swap(array, first, last);
            first++;
        }
    }

    private static void moveMedianToFirst(Endpoint[] array, int result, int a, int b, int c) {
        if (lessThan(array[a], array[b])) {
            if (lessThan(array[b], array[c])) {
                swap(array, result, b);
            } else if (lessThan(array[a], array[c])) {
                swap(array, result, c);
            } else {
                swap(array, result, a);
            }
        } else if (lessThan(array[a], array[c])) {
            swap(array, result, a);
        } else if (lessThan(array[b], array[c])) {
            swap(array, result, c);
        } else {
            swap(array, result, b);
        }
    }

    private static void heapSort(Endpoint[] array, int first, int last) {
        int count = last - first;
        for (int start = first + (count - 2) / 2; start >= first; start--) {
            siftDown(array, start, first, last);
        }
        for (int end = last - 1; end > first; end--) {
            swap(array, first, end);
            siftDown(array, first, first, end);
        }
    }

    private static void siftDown(Endpoint[] array, int root, int first, int last) {
        while (true) {
            int leftChild = first + ((root - first) * 2) + 1;
            if (leftChild >= last) {
                return;
            }

            int rightChild = leftChild + 1;
            int swapIndex = root;

            if (lessThan(array[swapIndex], array[leftChild])) {
                swapIndex = leftChild;
            }
            if (rightChild < last && lessThan(array[swapIndex], array[rightChild])) {
                swapIndex = rightChild;
            }
            if (swapIndex == root) {
                return;
            }

            swap(array, root, swapIndex);
            root = swapIndex;
        }
    }

    private static void swap(Endpoint[] array, int left, int right) {
        Endpoint temp = array[left];
        array[left] = array[right];
        array[right] = temp;
    }

    private static Map<String, Integer> buildGeneOrder(List<Gene> sortedGenes) {
        Map<String, Integer> geneOrder = new HashMap<>();
        for (int i = 0; i < sortedGenes.size(); i++) {
            geneOrder.put(sortedGenes.get(i).getName(), i);
        }
        return geneOrder;
    }

    private static int traverse(List<Endpoint> endpoints,
                                List<Segment> segments,
                                List<Gene> sortedGenes,
                                Map<String, Gene> geneMap,
                                Map<Integer, BlastRecord> blastRecordById,
                                Map<String, Integer> geneOrder) {
        int maxLevel = 1;

        for (Endpoint endpoint : endpoints) {
            if (!endpoint.start) {
                continue;
            }

            Gene gene = geneMap.get(endpoint.node.getName());
            List<Integer> cursor = gene.getCursor();
            int level;

            if (cursor.isEmpty()) {
                level = 1;
            } else {
                level = cursor.size() + 1;
                for (int i = 0; i < cursor.size(); i++) {
                    if (cursor.get(i) == 0) {
                        level = i + 1;
                        break;
                    }
                }
            }

            addBlock(endpoint.node, endpoint.end, level, sortedGenes, geneOrder);
            addMatchpoints(endpoint.index, level, segments, geneMap, blastRecordById);
            if (level > maxLevel) {
                maxLevel = level;
            }
        }

        return maxLevel;
    }

    private static void addBlock(Gene start,
                                 Gene end,
                                 int level,
                                 List<Gene> sortedGenes,
                                 Map<String, Integer> geneOrder) {
        Integer startIndex = geneOrder.get(start.getName());
        Integer endIndex = geneOrder.get(end.getName());
        if (startIndex == null || endIndex == null) {
            throw new IllegalStateException("Missing gene order for HTML generation");
        }

        for (int i = startIndex; i <= endIndex; i++) {
            Gene gene = sortedGenes.get(i);
            List<Integer> cursor = gene.getCursor();
            int size = cursor.size();
            if (size < level) {
                for (int j = size + 1; j < level; j++) {
                    cursor.add(0);
                }
                cursor.add(1);
            } else {
                cursor.set(level - 1, 1);
            }
        }
    }

    private static void addMatchpoints(int segmentIndex,
                                       int level,
                                       List<Segment> segments,
                                       Map<String, Gene> geneMap,
                                       Map<Integer, BlastRecord> blastRecordById) {
        Segment segment = segments.get(segmentIndex / 2);
        boolean useGene1 = segmentIndex % 2 == 0;

        for (int pairId : segment.getPairIds()) {
            BlastRecord record = requireBlastRecord(blastRecordById, pairId);
            Gene gene = geneMap.get(useGene1 ? record.getGene1() : record.getGene2());
            if (gene.getCursor().size() >= level) {
                gene.getCursor().set(level - 1, useGene1 ? pairId + 2 : -(pairId + 2));
            }
        }
    }

    private static int computeDepth(Gene gene) {
        int depth = 0;
        for (int value : gene.getCursor()) {
            if (value != 0) {
                depth++;
            }
        }
        return depth;
    }

    private static BlastRecord requireBlastRecord(Map<Integer, BlastRecord> blastRecordById, int pairId) {
        BlastRecord record = blastRecordById.get(pairId);
        if (record == null) {
            throw new IllegalStateException("Missing BLAST record for pairId " + pairId);
        }
        return record;
    }
}
