package org.example;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;

/**
 * 登录窗口
 */
public class LoginFrame extends JFrame {

    private final Connection conn;

    public LoginFrame(Connection conn) {
        this.conn = conn;
        setTitle("进销存管理系统 - 登录");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        // 输入面板
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // 标题
        JLabel titleLabel = new JLabel("超市进销存管理系统", SwingConstants.CENTER);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 20));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(titleLabel, gbc);
        gbc.gridwidth = 1;

        // 用户名
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("用户名："), gbc);
        JTextField userField = new JTextField(12);
        gbc.gridx = 1; gbc.gridy = 1;
        panel.add(userField, gbc);

        // 密码
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("密码："), gbc);
        JPasswordField pwdField = new JPasswordField(12);
        gbc.gridx = 1; gbc.gridy = 2;
        panel.add(pwdField, gbc);

        // 错误提示
        JLabel errorLabel = new JLabel("", SwingConstants.CENTER);
        errorLabel.setForeground(Color.RED);
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        panel.add(errorLabel, gbc);
        gbc.gridwidth = 1;

        // 登录按钮
        JButton loginBtn = new JButton("登  录");
        loginBtn.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        panel.add(loginBtn, gbc);

        // 登录按钮事件
        loginBtn.addActionListener(e -> {
            String name = userField.getText().trim();
            String pwd = new String(pwdField.getPassword());

            // 查 user 表验证用户名密码
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "SELECT username, role FROM user WHERE username = ? AND password = ?")) {
                ps.setString(1, name);
                ps.setString(2, pwd);
                java.sql.ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    String user = rs.getString("username");
                    String role = rs.getString("role");
                    dispose(); // 关闭登录窗
                    new MainFrame(conn, user, role).setVisible(true);
                } else {
                    errorLabel.setText("用户名或密码错误，请重试。");
                }
            } catch (Exception ex) {
                errorLabel.setText("登录异常：" + ex.getMessage());
            }
        });

        // 回车键也可登录
        pwdField.addActionListener(e -> loginBtn.doClick());

        add(panel);
        pack();
        setLocationRelativeTo(null); // 居中
    }
}
