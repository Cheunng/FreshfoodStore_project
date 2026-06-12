package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 负责登录认证，记住当前用户和角色
 *
 * 两个核心字段：
 *   currentUser — 当前登录的用户名（如 "admin"）
 *   currentRole — 当前用户的角色（"管理员" / "销售员" / "采购员"）
 *
 * 后面所有权限判断全靠这两个字段。
 */
public class Auth {

    private final Connection conn;
    private String currentUser;   // 登录成功后赋值
    private String currentRole;   // 登录成功后赋值

    public Auth(Connection conn) {
        this.conn = conn;
    }

    /**
     * 死循环登录，直到用户名密码正确才返回
     *
     * 为什么用死循环？
     *   用户可能输错，不能错一次就退出，要让他反复重试。
     *
     * 为什么密码用明文比对？
     *   WHERE password = ? 是直接比字符串，生产环境应该用哈希。
     *   但学生作业这样写最简单直观。
     */
    public void login() {
        while (true) {
            String name = Input.read("用户名：");
            String pwd  = Input.read("密码：");

            // try-with-resources：PreparedStatement 和 ResultSet 用完自动关闭
            // ? 是占位符，值由后面的 setString 填入，防止SQL注入
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT username, role FROM user WHERE username = ? AND password = ?")) {
                ps.setString(1, name);  // 第1个?填用户名
                ps.setString(2, pwd);   // 第2个?填密码

                // executeQuery() 把SQL发给MySQL执行，返回查到的结果集
                // ResultSet 像一个游标，初始指向第0行（表头前面）
                ResultSet rs = ps.executeQuery();

                // rs.next() 把游标往下移一行
                //   true  → 有数据（账号密码正确）
                //   false → 没数据（账号或密码错误）
                if (rs.next()) {
                    currentUser = rs.getString("username");  // 记住"谁在用"
                    currentRole = rs.getString("role");      // 记住"什么角色"
                    System.out.println("\n登录成功！欢迎 " + currentUser + "（角色：" + currentRole + "）\n");
                    return;   // 跳出死循环，登录结束
                }
                System.out.println("用户名或密码错误，请重试。\n");
                // 不return，循环继续，让用户重输

            } catch (SQLException e) {
                // 数据库崩了（比如MySQL挂了），打印异常但不退出
                // 循环继续，等MySQL恢复了还能重试
                System.out.println("登录异常：" + e.getMessage());
            }
        }
    }

    public String getUser()  { return currentUser; }
    public String getRole()  { return currentRole; }

    /**
     * 判断当前登录的人是不是指定角色
     * 用法：auth.isRole("管理员") → true 或 false
     *
     * Menu 里靠这个方法决定显示哪些菜单项、允许执行哪些操作。
     */
    public boolean isRole(String role) {
        return role.equals(currentRole);
    }
}
