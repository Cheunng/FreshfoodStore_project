package org.example;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * 负责所有控制台界面：主菜单 + 用户管理子菜单 + 权限校验
 *
 * 权限采用双重校验（双重保险）：
 *   第一重：printMainMenu() 按角色过滤显示 —— 你没权限的选项根本看不见
 *   第二重：handleMain() 执行前再验一次 —— 防止有人猜到选项编号直接输入
 *
 * 角色说明：
 *   管理员 — 全部功能
 *   销售员 — 查看商品、查看库存、查看销售记录、录入销售
 *   采购员 — 查看商品、查看库存、低库存告警、库存管理
 */
public class Menu {

    private final Auth auth;
    private final ProductService product;
    private final UserService user;

    public Menu(Connection conn, Auth auth) {
        this.auth = auth;
        this.product = new ProductService(conn);
        this.user = new UserService(conn);
    }

    /** 启动主菜单循环，用户选 0 才退出 */
    public void run() {
        while (true) {
            printMainMenu();   // 第一步：打印菜单（按角色过滤）
            String choice = Input.read("请输入选项编号：");
            try {
                handleMain(choice);   // 第二步：验权限 + 执行操作
            } catch (SQLException e) {
                // 有些操作没在内部 catch（比如 listProducts()）
                // 这里统一兜底，不会让程序崩溃
                System.out.println("操作失败：" + e.getMessage());
            }
        }
    }

    // ==================== 主菜单显示（第一重权限：控制显示）====================

    private void printMainMenu() {
        System.out.println("============ 进销存管理系统 ============");
        System.out.println("  1. 查看所有商品");          // 所有人都能看
        System.out.println("  2. 查看库存状态");          // 所有人都能看

        // 低库存告警：采购员和管理员需要关注补货
        if (auth.isRole("采购员") || auth.isRole("管理员")) {
            System.out.println("  3. 低库存告警");
        }

        // 管理员专属：商品增删改、日志、库存、用户管理
        if (auth.isRole("管理员")) {
            System.out.println("  4. 添加商品");
            System.out.println("  5. 修改商品信息");
            System.out.println("  6. 删除商品");
            System.out.println("  7. 查看操作日志");
            System.out.println("  8. 库存管理（修改库存/上下限）");
            System.out.println("  9. 用户管理");
        } else if (auth.isRole("采购员")) {
            // 采购员不看低库存告警后需要能改库存，否则告警了也干不了事
            System.out.println("  8. 库存管理（修改库存/上下限）");
        }

        // 销售员和管理员：跟销售打交道
        if (auth.isRole("销售员") || auth.isRole("管理员")) {
            System.out.println(" 10. 查看销售记录");
            System.out.println(" 11. 录入销售");
        }

        System.out.println("  0. 退出系统");
        System.out.println("========================================");
    }

    // ==================== 主菜单分发（第二重权限：执行前再验一次）====================

    private void handleMain(String choice) throws SQLException {
        switch (choice) {
            // ---------- 所有人可用 ----------
            case "1":  product.listProducts();  break;
            case "2":  product.stockStatus();   break;

            // ---------- 采购员 + 管理员 ----------
            case "3":
                if (!auth.isRole("采购员") && !auth.isRole("管理员")) {
                    System.out.println("权限不足！\n"); return;
                }
                product.restockAlert();
                break;

            // ---------- 管理员 ----------
            case "4":
                if (!auth.isRole("管理员")) { System.out.println("权限不足！\n"); return; }
                product.addProduct();
                break;
            case "5":
                if (!auth.isRole("管理员")) { System.out.println("权限不足！\n"); return; }
                product.updateProduct();
                break;
            case "6":
                if (!auth.isRole("管理员")) { System.out.println("权限不足！\n"); return; }
                product.deleteProduct();
                break;
            case "7":
                if (!auth.isRole("管理员")) { System.out.println("权限不足！\n"); return; }
                product.showLog();
                break;
            case "8":
                if (!auth.isRole("管理员") && !auth.isRole("采购员")) {
                    System.out.println("权限不足！\n"); return;
                }
                product.updateStock();
                break;
            case "9":
                if (!auth.isRole("管理员")) { System.out.println("权限不足！\n"); return; }
                userManagement();   // 进入用户管理子菜单
                break;

            // ---------- 销售员 + 管理员 ----------
            case "10":
                if (!auth.isRole("销售员") && !auth.isRole("管理员")) {
                    System.out.println("权限不足！\n"); return;
                }
                product.listSales();
                break;
            case "11":
                if (!auth.isRole("销售员") && !auth.isRole("管理员")) {
                    System.out.println("权限不足！\n"); return;
                }
                product.addSale();
                break;

            // ---------- 退出 ----------
            case "0":
                System.out.println("已退出，再见！");
                System.exit(0);   // 直接杀掉JVM进程

            default:
                System.out.println("无效选项！\n");
        }
    }

    // ==================== 用户管理子菜单 ====================

    /** 用户管理是一个子菜单，也是一个死循环，选0返回主菜单 */
    private void userManagement() throws SQLException {
        while (true) {
            System.out.println("======== 用户管理 ========");
            System.out.println(" 1. 查看所有用户");
            System.out.println(" 2. 添加用户");
            System.out.println(" 3. 修改用户角色");
            System.out.println(" 4. 删除用户");
            System.out.println(" 0. 返回主菜单");
            System.out.println("==========================");

            String c = Input.read("请输入选项：");
            switch (c) {
                case "1":  user.listAll();   break;
                case "2":  user.add();       break;
                // 把当前用户名传进去，用于"不能改/删自己"的判断
                case "3":  user.changeRole(auth.getUser()); break;
                case "4":  user.remove(auth.getUser());    break;
                case "0":  return;   // 退出子菜单，回到主菜单循环
                default:   System.out.println("无效选项！");
            }
        }
    }
}
