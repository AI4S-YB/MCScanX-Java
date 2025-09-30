import java.io.*;
import java.util.*;

// 精确调试显著性检验的差异
public class debug_significance_precise {
    public static void main(String[] args) throws IOException {
        System.out.println("=== 精确调试显著性检验差异 ===");
        
        // 测试几个具体的显著性检验计算
        testSpecificCases();
        
        // 对比排列函数的实现
        testPermutationFunction();
        
        // 测试Stirling公式的实现
        testStirlingFormula();
    }
    
    private static void testSpecificCases() {
        System.out.println("\\n1. 测试具体的显著性检验案例:");
        
        // 使用一些典型的参数值进行测试
        int[] nValues = {100, 200, 500, 1000};
        int[] mValues = {5, 10, 20, 50};
        
        for (int n : nValues) {
            for (int m : mValues) {
                if (m < n) {
                    double javaResult = lnPermutation(n, m);
                    double cppExpected = ln_fact_cpp_style(n) - ln_fact_cpp_style(n - m);
                    
                    double diff = Math.abs(javaResult - cppExpected);
                    
                    System.out.printf("ln_perm(%d, %d): Java=%.10f, C++=%.10f, 差异=%.2e\\n", 
                        n, m, javaResult, cppExpected, diff);
                    
                    if (diff > 1e-10) {
                        System.out.println("  ** 发现显著差异！");
                    }
                }
            }
        }
    }
    
    private static void testPermutationFunction() {
        System.out.println("\\n2. 测试排列函数的边界条件:");
        
        // 测试边界条件
        int[][] testCases = {
            {0, 0}, {1, 0}, {1, 1}, {5, 0}, {5, 1}, {5, 5}, {10, 5}, {100, 50}
        };
        
        for (int[] testCase : testCases) {
            int n = testCase[0];
            int m = testCase[1];
            
            double javaResult = lnPermutation(n, m);
            double cppResult = lnPermutationCppStyle(n, m);
            
            System.out.printf("边界测试 ln_perm(%d, %d): Java=%.6f, C++=%.6f\\n", 
                n, m, javaResult, cppResult);
        }
    }
    
    private static void testStirlingFormula() {
        System.out.println("\\n3. 测试Stirling公式实现:");
        
        int[] testValues = {1, 5, 10, 11, 12, 15, 20, 50, 100};
        
        for (int x : testValues) {
            double javaResult = lnFactorial(x);
            double cppResult = ln_fact_cpp_style(x);
            double diff = Math.abs(javaResult - cppResult);
            
            System.out.printf("ln_fact(%d): Java=%.10f, C++=%.10f, 差异=%.2e\\n", 
                x, javaResult, cppResult, diff);
            
            if (diff > 1e-12) {
                System.out.println("  ** Stirling公式差异！");
            }
        }
    }
    
    // Java实现的排列函数（修复后的版本）
    private static double lnPermutation(int n, int m) {
        if (m > n || m <= 0 || n < 0) {
            return 0.0;
        }
        if (m == 0) {
            return 0.0;
        }
        
        return lnFactorial(n) - lnFactorial(n - m);
    }
    
    // C++风格的排列函数（用于对比）
    private static double lnPermutationCppStyle(int n, int r) {
        if (r > n || r <= 0) return 0.0;
        return ln_fact_cpp_style(n) - ln_fact_cpp_style(n - r);
    }
    
    // Java实现的ln阶乘函数
    private static double lnFactorial(int x) {
        if (x < 12) {
            return Math.log(factorial(x));
        } else {
            double dx = x;
            double invx = 1.0 / dx;
            double invx2 = invx * invx;
            double invx3 = invx2 * invx;
            double invx5 = invx3 * invx2;
            double invx7 = invx5 * invx2;
            
            double sum = (dx + 0.5) * Math.log(dx) - dx;
            sum += Math.log(2 * Math.PI) / 2.0;
            sum += (invx / 12.0) - (invx3 / 360.0);
            sum += (invx5 / 1260.0) - (invx7 / 1680.0);
            
            return sum;
        }
    }
    
    // C++风格的ln阶乘函数（完全复制C++逻辑）
    private static double ln_fact_cpp_style(int x) {
        if (x < 12) {
            return Math.log(fact_cpp_style(x));
        } else {
            double dx = x;
            double invx = 1 / dx; // 注意：没有 .0
            double invx2 = invx * invx;
            double invx3 = invx2 * invx;
            double invx5 = invx3 * invx2;
            double invx7 = invx5 * invx2;
            
            double sum = ((dx + 0.5) * Math.log(dx)) - dx;
            sum += Math.log(2 * Math.PI) / 2; // 注意：没有 .0
            sum += invx / 12 - invx3 / 360; // 注意：没有 .0
            sum += invx5 / 1260 - invx7 / 1680; // 注意：没有 .0
            
            return sum;
        }
    }
    
    // Java实现的阶乘函数
    private static double factorial(int x) {
        double result = 1.0;
        while (x > 1) {
            result *= x--;
        }
        return result;
    }
    
    // C++风格的阶乘函数
    private static double fact_cpp_style(int x) {
        double ans = 1;
        while (x > 1) ans *= x--;
        return ans;
    }
}