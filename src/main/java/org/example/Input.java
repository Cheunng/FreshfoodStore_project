package org.example;

import java.math.BigDecimal;
import java.util.Scanner;

/**
 * 安全输入工具 —— 所有方法都是 static，不用 new 直接用
 *
 * 每个方法内部都是死循环 + try-catch：
 *   用户输入非法值 → 打印提示 → 循环重试
 *   绝不崩溃，绝不让非法值进入后面的业务逻辑
 */
public class Input {

    // Scanner 读控制台输入，全局共享一个（System.in 关闭了就没了）
    private static final Scanner sc = new Scanner(System.in);

    /** 读一行字符串，原样返回 */
    public static String read(String prompt) {
        System.out.print(prompt);
        return sc.nextLine();
    }

    /**
     * 读整数，输入"abc"会提示重输，无限循环直到给一个合法整数
     *
     * Integer.parseInt() 遇到非数字字符串会抛 NumberFormatException
     * 被 catch 住 → 打印提示 → 循环继续
     */
    public static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine());
            } catch (NumberFormatException e) {
                System.out.println("请输入整数！");
            }
        }
    }

    /**
     * 读 BigDecimal（适合金额、数量等精确小数）
     *
     * 为什么不用 double？
     *   double 是二进制浮点数，0.1 + 0.2 不一定等于 0.3
     *   BigDecimal 是十进制精确计算，金额不能有误差
     */
    public static BigDecimal readDecimal(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return new BigDecimal(sc.nextLine());
            } catch (NumberFormatException e) {
                System.out.println("请输入有效数字！");
            }
        }
    }

    /**
     * 读角色，只接受数据库里存在的三种值
     *
     * 数据库 user 表的 role 列是 ENUM('管理员','销售员','采购员')
     * 输入其他值 → 打印提示 → 循环重试
     */
    public static String readRole() {
        while (true) {
            System.out.print("角色（管理员 / 销售员 / 采购员）：");
            String r = sc.nextLine();
            if ("管理员".equals(r) || "销售员".equals(r) || "采购员".equals(r)) {
                return r;
            }
            System.out.println("无效角色，请重新输入！");
        }
    }
}
