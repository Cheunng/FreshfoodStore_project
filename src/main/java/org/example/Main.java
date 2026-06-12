package org.example;

import javax.swing.*;

/**
 * 程序入口
 *
 * 运行顺序：
 *   1. 连接数据库（Database）
 *   2. 打开登录窗口（LoginFrame）—— 不通过就一直重试
 *   3. 登录成功后打开主窗口（MainFrame）—— 所有操作通过菜单栏完成
 *
 * 如果想切回控制台版本：
 *   Database db = new Database();
 *   db.connect();
 *   Auth auth = new Auth(db.getConnection());
 *   auth.login();
 *   Menu menu = new Menu(db.getConnection(), auth);
 *   menu.run();
 */
public class Main {
    public static void main(String[] args) {
        // 设置 Swing 中文外观
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        // 第一步：建立数据库连接（连不上直接退出）
        Database db = new Database();
        db.connect();

        // 第二步：打开登录窗口
        // 登录成功后 LoginFrame 会自动关闭并打开 MainFrame
        SwingUtilities.invokeLater(() -> new LoginFrame(db.getConnection()).setVisible(true));
    }
}
