package org.mcscanx.cli;

import org.mcscanx.config.InputFiles;
import org.mcscanx.config.OutputOptions;
import org.mcscanx.core.SyntenyParameters;
import org.mcscanx.enums.SimilarityFileType;

/**
 * Command line argument parser for MCScanX applications
 * 
 * This class provides enhanced command line parsing capabilities supporting
 * both legacy prefix-based usage and new flexible file path specifications.
 * 
 * @author MCScanX Java Team
 * @version 1.0.0
 * @since 1.0.0
 */
public class CommandLineParser {
    
    /**
     * Represents the parsing result of command line arguments
     */
    public static class ParsedArgs {
        private InputFiles inputFiles;
        private OutputOptions outputOptions;
        private SyntenyParameters parameters;
        private boolean showHelp;
        private boolean pairwiseOnly;
        
        public ParsedArgs() {
            this.parameters = new SyntenyParameters();
            this.showHelp = false;
            this.pairwiseOnly = false;
        }
        
        // Getters and setters
        public InputFiles getInputFiles() { return inputFiles; }
        public void setInputFiles(InputFiles inputFiles) { this.inputFiles = inputFiles; }
        
        public OutputOptions getOutputOptions() { return outputOptions; }
        public void setOutputOptions(OutputOptions outputOptions) { this.outputOptions = outputOptions; }
        
        public SyntenyParameters getParameters() { return parameters; }
        public void setParameters(SyntenyParameters parameters) { this.parameters = parameters; }
        
        public boolean isShowHelp() { return showHelp; }
        public void setShowHelp(boolean showHelp) { this.showHelp = showHelp; }
        
        public boolean isPairwiseOnly() { return pairwiseOnly; }
        public void setPairwiseOnly(boolean pairwiseOnly) { this.pairwiseOnly = pairwiseOnly; }
    }
    
    /**
     * Parses command line arguments for MCScanX
     * 
     * @param args Command line arguments
     * @return ParsedArgs containing parsed configuration
     * @throws IllegalArgumentException if arguments are invalid
     */
    public static ParsedArgs parseMCScanXArgs(String[] args) throws IllegalArgumentException {
        if (args.length == 0) {
            ParsedArgs result = new ParsedArgs();
            result.setShowHelp(true);
            return result;
        }
        
        ParsedArgs result = new ParsedArgs();
        SyntenyParameters params = new SyntenyParameters();
        
        // Check if using new flexible file path format
        if (isFlexibleFormat(args)) {
            parseFlexibleFormat(args, result, params);
        } else {
            // Legacy prefix-based format
            parseLegacyFormat(args, result, params);
        }
        
        result.setParameters(params);
        return result;
    }
    
    /**
     * Parses command line arguments for DuplicateGeneClassifier
     * 
     * @param args Command line arguments
     * @return ParsedArgs containing parsed configuration
     * @throws IllegalArgumentException if arguments are invalid
     */
    public static ParsedArgs parseClassifierArgs(String[] args) throws IllegalArgumentException {
        if (args.length == 0) {
            ParsedArgs result = new ParsedArgs();
            result.setShowHelp(true);
            return result;
        }
        
        ParsedArgs result = new ParsedArgs();
        SyntenyParameters params = new SyntenyParameters();
        
        // Check if using new flexible file path format
        if (isFlexibleFormat(args)) {
            parseFlexibleFormatClassifier(args, result, params);
        } else {
            // Legacy prefix-based format
            parseLegacyFormatClassifier(args, result, params);
        }
        
        result.setParameters(params);
        return result;
    }
    
    /**
     * Determines if arguments use the new flexible file path format
     */
    private static boolean isFlexibleFormat(String[] args) {
        for (String arg : args) {
            if (arg.equals("--gff") || arg.equals("--blast") || arg.equals("--homology") || 
                arg.equals("--similarity") || arg.equals("--output") || arg.equals("--gene-type")) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Parses arguments in the new flexible format for MCScanX
     */
    private static void parseFlexibleFormat(String[] args, ParsedArgs result, SyntenyParameters params) {
        InputFiles.Builder inputBuilder = InputFiles.builder();
        OutputOptions.Builder outputBuilder = OutputOptions.builder();
        
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            
            if (arg.equals("-h") || arg.equals("--help")) {
                result.setShowHelp(true);
                return;
            } else if (arg.equals("-a") || arg.equals("--pairwise-only")) {
                result.setPairwiseOnly(true);
                outputBuilder.generateHtml(false);
            } else if (arg.equals("--gff") && i + 1 < args.length) {
                inputBuilder.gffFile(args[++i]);
            } else if (arg.equals("--blast") && i + 1 < args.length) {
                inputBuilder.blastFile(args[++i]);
            } else if (arg.equals("--homology") && i + 1 < args.length) {
                inputBuilder.homologyFile(args[++i]);
            } else if (arg.equals("--similarity") && i + 1 < args.length) {
                inputBuilder.similarityFile(args[++i]);
            } else if (arg.equals("--output") && i + 1 < args.length) {
                outputBuilder.collinearityFile(args[++i]);
            } else if (arg.equals("--html-dir") && i + 1 < args.length) {
                outputBuilder.htmlDirectory(args[++i]);
            } else if (arg.equals("--gene-type") && i + 1 < args.length) {
                outputBuilder.geneTypeFile(args[++i]);
            } else if (parseParameterArg(arg, args, i, params)) {
                if (needsValue(arg)) i++; // Skip the value
            } else {
                throw new IllegalArgumentException("Unknown argument: " + arg);
            }
        }
        
        result.setInputFiles(inputBuilder.build());
        result.setOutputOptions(outputBuilder.build());
    }
    
    /**
     * Parses arguments in the legacy prefix format for MCScanX
     */
    private static void parseLegacyFormat(String[] args, ParsedArgs result, SyntenyParameters params) {
        String prefix = args[0];
        
        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("-h")) {
                result.setShowHelp(true);
                return;
            } else if (arg.equals("-a")) {
                result.setPairwiseOnly(true);
            } else if (parseParameterArg(arg, args, i, params)) {
                if (needsValue(arg)) i++; // Skip the value
            }
        }
        
        // Create input and output configurations from prefix
        InputFiles inputFiles = InputFiles.builder()
            .gffFile(prefix + ".gff")
            .similarityFile(prefix + ".blast")
            .similarityType(SimilarityFileType.AUTO_DETECT)
            .build();
            
        OutputOptions.Builder outputBuilder = OutputOptions.builder()
            .collinearityFile(prefix + ".collinearity");
            
        if (!result.isPairwiseOnly()) {
            outputBuilder.htmlDirectory(prefix + ".html");
        }
        
        result.setInputFiles(inputFiles);
        result.setOutputOptions(outputBuilder.build());
    }
    
    /**
     * Parses arguments in the new flexible format for DuplicateGeneClassifier
     */
    private static void parseFlexibleFormatClassifier(String[] args, ParsedArgs result, SyntenyParameters params) {
        InputFiles.Builder inputBuilder = InputFiles.builder();
        String geneTypeFile = null;
        
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            
            if (arg.equals("-h") || arg.equals("--help")) {
                result.setShowHelp(true);
                return;
            } else if (arg.equals("--gff") && i + 1 < args.length) {
                inputBuilder.gffFile(args[++i]);
            } else if (arg.equals("--blast") && i + 1 < args.length) {
                inputBuilder.blastFile(args[++i]);
            } else if (arg.equals("--homology") && i + 1 < args.length) {
                inputBuilder.homologyFile(args[++i]);
            } else if (arg.equals("--similarity") && i + 1 < args.length) {
                inputBuilder.similarityFile(args[++i]);
            } else if (arg.equals("--gene-type") && i + 1 < args.length) {
                geneTypeFile = args[++i];
            } else if (parseParameterArg(arg, args, i, params)) {
                if (needsValue(arg)) i++; // Skip the value
            } else {
                throw new IllegalArgumentException("Unknown argument: " + arg);
            }
        }
        
        result.setInputFiles(inputBuilder.build());
        
        // Create minimal OutputOptions for DuplicateGeneClassifier
        OutputOptions outputOptions = new OutputOptions();
        if (geneTypeFile != null) {
            outputOptions.setGeneTypeFile(geneTypeFile);
        }
        
        result.setOutputOptions(outputOptions);
    }
    
    /**
     * Parses arguments in the legacy prefix format for DuplicateGeneClassifier
     */
    private static void parseLegacyFormatClassifier(String[] args, ParsedArgs result, SyntenyParameters params) {
        String prefix = args[0];
        
        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("-h")) {
                result.setShowHelp(true);
                return;
            } else if (parseParameterArg(arg, args, i, params)) {
                if (needsValue(arg)) i++; // Skip the value
            }
        }
        
        // Create input and output configurations from prefix
        InputFiles inputFiles = InputFiles.builder()
            .gffFile(prefix + ".gff")
            .similarityFile(prefix + ".blast")
            .similarityType(SimilarityFileType.AUTO_DETECT)
            .build();
            
        // Create minimal OutputOptions for DuplicateGeneClassifier (no collinearity required)
        OutputOptions outputOptions = new OutputOptions();
        outputOptions.setGeneTypeFile(prefix + ".gene_type");
        
        result.setInputFiles(inputFiles);
        result.setOutputOptions(outputOptions);
    }
    
    /**
     * Parses a parameter argument
     */
    private static boolean parseParameterArg(String arg, String[] args, int index, SyntenyParameters params) {
        try {
            if (arg.equals("-k") && index + 1 < args.length) {
                params.setMatchScore(Integer.parseInt(args[index + 1]));
                return true;
            } else if (arg.equals("-g") && index + 1 < args.length) {
                params.setGapPenalty(Integer.parseInt(args[index + 1]));
                return true;
            } else if (arg.equals("-s") && index + 1 < args.length) {
                params.setMatchSize(Integer.parseInt(args[index + 1]));
                return true;
            } else if (arg.equals("-e") && index + 1 < args.length) {
                params.setEValue(Double.parseDouble(args[index + 1]));
                return true;
            } else if (arg.equals("-m") && index + 1 < args.length) {
                params.setMaxGaps(Integer.parseInt(args[index + 1]));
                return true;
            } else if (arg.equals("-b") && index + 1 < args.length) {
                params.setInSynteny(Integer.parseInt(args[index + 1]));
                return true;
            } else if (arg.equals("-n") && index + 1 < args.length) {
                params.setNProximal(Integer.parseInt(args[index + 1]));
                return true;
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid parameter value for " + arg + ": " + args[index + 1]);
        }
        return false;
    }
    
    /**
     * Checks if an argument requires a value
     */
    private static boolean needsValue(String arg) {
        return arg.equals("-k") || arg.equals("-g") || arg.equals("-s") || 
               arg.equals("-e") || arg.equals("-m") || arg.equals("-b") || arg.equals("-n") ||
               arg.equals("--gff") || arg.equals("--blast") || arg.equals("--homology") ||
               arg.equals("--similarity") || arg.equals("--output") || arg.equals("--html-dir") ||
               arg.equals("--gene-type");
    }
    
    /**
     * Prints usage information for MCScanX
     */
    public static void printMCScanXHelp() {
        System.out.println("MCScanX - Java Implementation");
        System.out.println();
        System.out.println("LEGACY USAGE (prefix-based):");
        System.out.println("  java -cp . org.mcscanx.MCScanX prefix_fn [options]");
        System.out.println();
        System.out.println("NEW FLEXIBLE USAGE:");
        System.out.println("  java -cp . org.mcscanx.MCScanX --gff file.gff --blast file.blast --output result.collinearity [options]");
        System.out.println();
        System.out.println("Input Options (flexible format):");
        System.out.println("  --gff FILE           Gene position file (GFF format)");
        System.out.println("  --blast FILE         BLAST results file (m8 format)");
        System.out.println("  --homology FILE      Homology file (gene pairs)");
        System.out.println("  --similarity FILE    Similarity file (auto-detected format)");
        System.out.println();
        System.out.println("Output Options (flexible format):");
        System.out.println("  --output FILE        Collinearity output file");
        System.out.println("  --html-dir DIR       HTML visualization directory");
        System.out.println();
        System.out.println("Analysis Options:");
        System.out.println("  -k MATCH_SCORE       final score=MATCH_SCORE+NUM_GAPS*GAP_PENALTY (default: 50)");
        System.out.println("  -g GAP_PENALTY       gap penalty (default: -1)");
        System.out.println("  -s MATCH_SIZE        number of genes required to call synteny (default: 5)");
        System.out.println("  -e E_VALUE           alignment significance (default: 1e-05)");
        System.out.println("  -m MAX_GAPS          maximum gaps allowed (default: 20)");
        System.out.println("  -a, --pairwise-only  only builds the pairwise blocks (.collinearity file)");
        System.out.println("  -b PATTERN           0:intra- and inter-species (default); 1:intra-species; 2:inter-species");
        System.out.println("  -h, --help           print this help");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  # Legacy format");
        System.out.println("  java -cp . org.mcscanx.MCScanX data/example -s 5 -e 1e-05");
        System.out.println();
        System.out.println("  # Flexible format");
        System.out.println("  java -cp . org.mcscanx.MCScanX --gff genes.gff --blast similarity.blast --output results.collinearity");
    }
    
    /**
     * Prints usage information for DuplicateGeneClassifier
     */
    public static void printClassifierHelp() {
        System.out.println("Duplicate Gene Classifier - Java Implementation");
        System.out.println();
        System.out.println("LEGACY USAGE (prefix-based):");
        System.out.println("  java -cp . org.mcscanx.classifier.DuplicateGeneClassifier prefix_fn [options]");
        System.out.println();
        System.out.println("NEW FLEXIBLE USAGE:");
        System.out.println("  java -cp . org.mcscanx.classifier.DuplicateGeneClassifier --gff file.gff --blast file.blast --gene-type result.gene_type [options]");
        System.out.println();
        System.out.println("Input Options (flexible format):");
        System.out.println("  --gff FILE           Gene position file (GFF format)");
        System.out.println("  --blast FILE         BLAST results file (m8 format)");
        System.out.println("  --homology FILE      Homology file (gene pairs)");
        System.out.println("  --similarity FILE    Similarity file (auto-detected format)");
        System.out.println();
        System.out.println("Output Options (flexible format):");
        System.out.println("  --gene-type FILE     Gene type classification output file");
        System.out.println();
        System.out.println("Analysis Options:");
        System.out.println("  -k MATCH_SCORE       final score=MATCH_SCORE+NUM_GAPS*GAP_PENALTY (default: 50)");
        System.out.println("  -g GAP_PENALTY       gap penalty (default: -1)");
        System.out.println("  -s MATCH_SIZE        number of genes required to call synteny (default: 5)");
        System.out.println("  -e E_VALUE           alignment significance (default: 1e-05)");
        System.out.println("  -m MAX_GAPS          maximum gaps allowed (default: 20)");
        System.out.println("  -n N_PROXIMAL        maximum distance (# of genes) to call proximal (default: 10)");
        System.out.println("  -h, --help           print this help");
        System.out.println();
        System.out.println("Output:");
        System.out.println("  0 = singleton, 1 = dispersed, 2 = proximal, 3 = tandem, 4 = segmental");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  # Legacy format");
        System.out.println("  java -cp . org.mcscanx.classifier.DuplicateGeneClassifier data/example");
        System.out.println();
        System.out.println("  # Flexible format");
        System.out.println("  java -cp . org.mcscanx.classifier.DuplicateGeneClassifier --gff genes.gff --blast similarity.blast --gene-type gene_types.txt");
    }
}