package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 负责用户表的增删改查（只有管理员能用）
 *
 * 安全规则：
 *   1. 不能改自己的角色（防止把自己降级，没人能管系统了）
 *   2. 不能删自己（同理）
 *   3. 所有SQL都用 PreparedStatement + ?，防止注入
 */
public class UserService {

    private final Connection conn;

    public UserService(Connection conn) {
        this.conn = conn;
    }

    // ==================== GUI 支持方法 ====================

    /** GUI 用：返回用户列表数据，第一行是列名 */
    public List<String[]> listAllToList() throws SQLException {
        List<String[]> result = new ArrayList<>();
        result.add(new String[]{"用户ID", "用户名", "角色"});
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT user_id, username, role FROM user");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new String[]{
                    String.valueOf(rs.getInt("user_id")),
                    rs.getString("username"),
                    rs.getString("role")
                });
            }
        }
        return result;
    }

    /** GUI 版添加用户：返回 null 表示成功，否则返回错误信息 */
    public String addUserGUI(String name, String pwd, String role) {
        if (name == null || name.isBlank()) return "用户名不能为空！";
        if (pwd == null || pwd.isBlank()) return "密码不能为空！";
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO user(username, password, role) VALUES (?,?,?)")) {
            ps.setString(1, name); ps.setString(2, pwd); ps.setString(3, role);
            ps.executeUpdate();
            return null;
        } catch (SQLException e) {
            if (e.getMessage().contains("Duplicate")) return "用户名已存在！";
            return e.getMessage();
        }
    }

    // ==================== 控制台用方法 ====================

    /** 列出所有用户：ID、用户名、角色 */
    public void listAll() throws SQLException {
        // try-with-resources：PreparedStatement 和 ResultSet 用完自动关闭
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT user_id, username, role FROM user");
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\nID\t用户名\t角色");
            System.out.println("─".repeat(30));

            // while (rs.next())：循环读每一行，读到false为止
            while (rs.next()) {
                System.out.printf("%d\t%s\t%s\n",
                        rs.getInt("user_id"),       // 第一列：用户ID
                        rs.getString("username"),    // 第二列：用户名
                        rs.getString("role"));       // 第三列：角色
            }
            System.out.println();
        }
    }

    /** 添加用户：输入用户名、密码、角色，INSERT 进 user 表 */
    public void add() {
        String name = Input.read("用户名：");
        if (name.isBlank()) { System.out.println("用户名不能为空！\n"); return; }

        String pwd = Input.read("密码：");
        if (pwd.isBlank()) { System.out.println("密码不能为空！\n"); return; }

        String role = Input.readRole();   // 只接受 管理员/销售员/采购员

        // ? 占位符，值靠 setString 填入，防止SQL注入
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO user(username, password, role) VALUES (?,?,?)")) {
            ps.setString(1, name);
            ps.setString(2, pwd);
            ps.setString(3, role);
            ps.executeUpdate();   // INSERT/UPDATE/DELETE 用 executeUpdate()
            System.out.println("用户创建成功！\n");
        } catch (SQLException e) {
            // username 列有 UNIQUE 约束，重名会报 Duplicate
            if (e.getMessage().contains("Duplicate")) {
                System.out.println("用户名已存在！\n");
            } else {
                System.out.println("创建失败：" + e.getMessage() + "\n");
            }
        }
    }

    /**
     * 修改用户角色
     * @param currentUser 当前登录的用户名（用 getUsername 查出来的）
     *
     * 关键校验：不能改自己的角色
     * 原因：万一把自己从管理员改成销售员，就没人能管系统了
     */
    public void changeRole(String currentUser) {
        String name = Input.read("要修改的用户名：");
        if (name.equals(currentUser)) {
            System.out.println("不能修改自己的角色！\n");
            return;
        }
        String newRole = Input.readRole();

        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE user SET role = ? WHERE username = ?")) {
            ps.setString(1, newRole);
            ps.setString(2, name);
            int rows = ps.executeUpdate();  // 返回受影响行数
            // 如果 rows == 0，说明 WHERE username=? 没匹配到任何人
            System.out.println(rows > 0 ? "角色修改成功！\n" : "用户不存在！\n");
        } catch (SQLException e) {
            System.out.println("修改失败：" + e.getMessage() + "\n");
        }
    }

    /**
     * 删除用户
     * @param currentUser 当前登录的用户名
     *
     * 关键校验：不能删自己
     */
    public void remove(String currentUser) {
        String name = Input.read("要删除的用户名：");
        if (name.equals(currentUser)) {
            System.out.println("不能删除自己！\n");
            return;
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM user WHERE username = ?")) {
            ps.setString(1, name);
            int rows = ps.executeUpdate();
            System.out.println(rows > 0 ? "用户已删除！\n" : "用户不存在！\n");
        } catch (SQLException e) {
            System.out.println("删除失败：" + e.getMessage() + "\n");
        }
    }
}
