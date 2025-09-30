package org.mcscanx;

import org.mcscanx.MCScanX;
import org.mcscanx.classifier.DuplicateGeneClassifier;
import org.mcscanx.core.SyntenyParameters;

import java.io.IOException;

/**
 * 性能基准测试类
 * 
 * 测量MCScanX Java实现的执行时间和内存使用情况
 * 比较优化前后的性能差异
 */
public class BenchmarkTest {
    
    private static final String TEST_PREFIX = "program/MCScanX-master/data/at";
    private static final int WARMUP_RUNS = 2;
    private static final int BENCHMARK_RUNS = 3;
    
    public static void main(String[] args) {
        System.out.println("MCScanX Java Implementation - Performance Benchmark");
        System.out.println("====================================================");
        System.out.println();
        
        try {
            benchmarkMCScanX();
            System.out.println();
            benchmarkDuplicateClassifier();
        } catch (Exception e) {
            System.err.println("Benchmark failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void benchmarkMCScanX() throws IOException {
        System.out.println("Benchmarking MCScanX Core Algorithm");
        System.out.println("-----------------------------------");
        
        // 预热JVM
        System.out.println("Warming up JVM...");
        for (int i = 0; i < WARMUP_RUNS; i++) {
            runMCScanX();
            System.gc(); // 建议垃圾回收
            try { Thread.sleep(1000); } catch (InterruptedException e) {}
        }
        
        // 正式基准测试
        System.out.println("Running benchmark...");
        long totalTime = 0;
        long maxMemory = 0;
        
        for (int i = 0; i < BENCHMARK_RUNS; i++) {
            Runtime runtime = Runtime.getRuntime();
            long startMemory = runtime.totalMemory() - runtime.freeMemory();
            
            long startTime = System.currentTimeMillis();
            runMCScanX();
            long endTime = System.currentTimeMillis();
            
            long endMemory = runtime.totalMemory() - runtime.freeMemory();
            long memoryUsed = endMemory - startMemory;
            
            long executionTime = endTime - startTime;
            totalTime += executionTime;
            maxMemory = Math.max(maxMemory, memoryUsed);
            
            System.out.printf("Run %d: %d ms, Memory: %.2f MB%n", 
                             i + 1, executionTime, memoryUsed / (1024.0 * 1024.0));
        }
        
        double avgTime = totalTime / (double) BENCHMARK_RUNS;
        System.out.println();
        System.out.printf("Average execution time: %.2f ms%n", avgTime);
        System.out.printf("Peak memory usage: %.2f MB%n", maxMemory / (1024.0 * 1024.0));
        
        // 与原始C++程序比较
        double cppTime = 2100; // 原始C++程序约2.1秒
        double speedup = cppTime / avgTime;
        System.out.printf("Performance vs C++ (%.1fs): %.2fx %s%n", 
                         cppTime / 1000.0, 
                         Math.abs(speedup),
                         speedup >= 1.0 ? "faster" : "slower");
    }
    
    private static void benchmarkDuplicateClassifier() throws IOException {
        System.out.println("Benchmarking Duplicate Gene Classifier");
        System.out.println("--------------------------------------");
        
        // 预热
        for (int i = 0; i < WARMUP_RUNS; i++) {
            runDuplicateClassifier();
            System.gc();
            try { Thread.sleep(1000); } catch (InterruptedException e) {}
        }
        
        // 基准测试
        long totalTime = 0;
        long maxMemory = 0;
        
        for (int i = 0; i < BENCHMARK_RUNS; i++) {
            Runtime runtime = Runtime.getRuntime();
            long startMemory = runtime.totalMemory() - runtime.freeMemory();
            
            long startTime = System.currentTimeMillis();
            runDuplicateClassifier();
            long endTime = System.currentTimeMillis();
            
            long endMemory = runtime.totalMemory() - runtime.freeMemory();
            long memoryUsed = endMemory - startMemory;
            
            long executionTime = endTime - startTime;
            totalTime += executionTime;
            maxMemory = Math.max(maxMemory, memoryUsed);
            
            System.out.printf("Run %d: %d ms, Memory: %.2f MB%n", 
                             i + 1, executionTime, memoryUsed / (1024.0 * 1024.0));
        }
        
        double avgTime = totalTime / (double) BENCHMARK_RUNS;
        System.out.println();
        System.out.printf("Average execution time: %.2f ms%n", avgTime);
        System.out.printf("Peak memory usage: %.2f MB%n", maxMemory / (1024.0 * 1024.0));
    }
    
    private static void runMCScanX() throws IOException {
        MCScanX mcscanx = new MCScanX();
        SyntenyParameters params = new SyntenyParameters();
        mcscanx.setParameters(params);
        mcscanx.run(TEST_PREFIX);
    }
    
    private static void runDuplicateClassifier() throws IOException {
        DuplicateGeneClassifier classifier = new DuplicateGeneClassifier();
        SyntenyParameters params = new SyntenyParameters();
        classifier.setParameters(params);
        
        // 使用临时输出文件避免覆盖
        String tempPrefix = TEST_PREFIX + "_benchmark_" + System.currentTimeMillis();
        classifier.classify(tempPrefix);
        
        // 清理临时文件
        java.io.File tempFile = new java.io.File(tempPrefix + ".gene_type");
        if (tempFile.exists()) {
            tempFile.delete();
        }
    }
    
    /**
     * 内存使用情况分析
     */
    public static void analyzeMemoryUsage() {
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        
        System.out.println("Memory Analysis:");
        System.out.printf("Max memory: %.2f MB%n", maxMemory / (1024.0 * 1024.0));
        System.out.printf("Total memory: %.2f MB%n", totalMemory / (1024.0 * 1024.0));
        System.out.printf("Used memory: %.2f MB%n", usedMemory / (1024.0 * 1024.0));
        System.out.printf("Free memory: %.2f MB%n", freeMemory / (1024.0 * 1024.0));
    }
}