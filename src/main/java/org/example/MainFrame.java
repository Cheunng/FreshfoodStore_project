package org.example;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

/**
 * 主窗口 —— 所有业务操作都在这里
 *
 * 布局：
 *   顶部菜单栏（按角色过滤）
 *   中央 JTable（显示查询结果）
 *   底部状态栏（当前用户 + 角色）
 */
public class MainFrame extends JFrame {

    private final Connection conn;
    private final String currentUser;
    private final String currentRole;
    private final ProductService product;
    private final UserService user;

    private JTable table;
    private DefaultTableModel tableModel;

    public MainFrame(Connection conn, String currentUser, String currentRole) {
        this.conn = conn;
        this.currentUser = currentUser;
        this.currentRole = currentRole;
        this.product = new ProductService(conn);
        this.user = new UserService(conn);

        setTitle("进销存管理系统");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);

        initUI();
        setLocationRelativeTo(null);
    }

    // ==================== 初始化界面 ====================

    private void initUI() {
        setLayout(new BorderLayout());

        // 顶部：菜单栏
        setJMenuBar(createMenuBar());

        // 中央：表格
        tableModel = new DefaultTableModel();
        table = new JTable(tableModel);
        table.setRowHeight(24);
        table.getTableHeader().setFont(new Font("微软雅黑", Font.PLAIN, 13));
        table.setFont(new Font("微软雅黑", Font.PLAIN, 13));
        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        // 底部：状态栏
        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusBar.setBorder(BorderFactory.createEtchedBorder());
        statusBar.add(new JLabel("当前用户：" + currentUser));
        statusBar.add(new JLabel("|"));
        statusBar.add(new JLabel("角色：" + currentRole));
        add(statusBar, BorderLayout.SOUTH);
    }

    // ==================== 菜单栏（第一重权限：控制显示）====================

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();

        // ---- 查询菜单（所有人） ----
        JMenu queryMenu = new JMenu("查询");
        addMenuItem(queryMenu, "查看所有商品", e -> showQuery(
                "SELECT * FROM v_product_detail ORDER BY product_id"));
        addMenuItem(queryMenu, "查看库存状态", e -> showQuery(
                "SELECT * FROM v_stock_status"));

        // 低库存告警（采购员 + 管理员）
        if (isRole("采购员") || isRole("管理员")) {
            addMenuItem(queryMenu, "低库存告警", e -> showQuery(
                    "SELECT * FROM v_restock_alert"));
        }
        bar.add(queryMenu);

        // ---- 管理菜单（管理员 + 部分采购员） ----
        JMenu mgmtMenu = new JMenu("管理");

        if (isRole("管理员")) {
            addMenuItem(mgmtMenu, "添加商品", e -> showAddProductDialog());
            addMenuItem(mgmtMenu, "修改商品信息", e -> showUpdateProductDialog());
            addMenuItem(mgmtMenu, "删除商品", e -> showDeleteProductDialog());
            mgmtMenu.addSeparator();
            addMenuItem(mgmtMenu, "查看操作日志", e -> showQuery(
                    "SELECT * FROM product_log ORDER BY action_time DESC LIMIT 50"));
        }

        // 库存管理（管理员 + 采购员）
        if (isRole("管理员") || isRole("采购员")) {
            addMenuItem(mgmtMenu, "库存管理", e -> showUpdateStockDialog());
        }
        bar.add(mgmtMenu);

        // ---- 销售菜单（销售员 + 管理员） ----
        if (isRole("销售员") || isRole("管理员")) {
            JMenu saleMenu = new JMenu("销售");
            addMenuItem(saleMenu, "查看销售记录", e -> showQuery(
                    "SELECT * FROM v_sales_detail ORDER BY sale_date DESC LIMIT 50"));
            addMenuItem(saleMenu, "录入销售", e -> showAddSaleDialog());
            bar.add(saleMenu);
        }

        // ---- 用户管理菜单（管理员） ----
        if (isRole("管理员")) {
            JMenu userMenu = new JMenu("用户管理");
            addMenuItem(userMenu, "查看所有用户", e -> showUserList());
            addMenuItem(userMenu, "添加用户", e -> showAddUserDialog());
            addMenuItem(userMenu, "修改用户角色", e -> showChangeRoleDialog());
            addMenuItem(userMenu, "删除用户", e -> showDeleteUserDialog());
            bar.add(userMenu);
        }

        return bar;
    }

    // ==================== 权限判断 ====================

    private boolean isRole(String role) {
        return role.equals(currentRole);
    }

    // ==================== 通用方法 ====================

    /** 菜单项快捷创建 */
    private void addMenuItem(JMenu menu, String text, java.awt.event.ActionListener action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(action);
        menu.add(item);
    }

    /** 执行查询并在表格中显示 */
    private void showQuery(String sql) {
        try {
            List<String[]> data = product.queryToList(sql);
            updateTable(data);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "查询失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 用数据更新表格 */
    private void updateTable(List<String[]> data) {
        tableModel.setRowCount(0);
        tableModel.setColumnCount(0);
        if (data == null || data.isEmpty()) {
            tableModel.addColumn("提示");
            tableModel.addRow(new Object[]{"（暂无数据）"});
            return;
        }
        // 第一行是列名
        String[] headers = data.get(0);
        for (String h : headers) tableModel.addColumn(h);
        // 后续行是数据
        for (int i = 1; i < data.size(); i++) {
            tableModel.addRow(data.get(i));
        }
    }

    /** 刷新用户列表 */
    private void showUserList() {
        try {
            updateTable(user.listAllToList());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "查询失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ==================== 添加商品对话框 ====================

    private void showAddProductDialog() {
        JDialog dialog = new JDialog(this, "添加商品", true);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // 先查分类列表，拼成下拉选项
        String[] categories;
        try {
            List<String[]> cats = product.queryToList("SELECT category_id, category_name FROM category");
            categories = new String[cats.size() - 1]; // 去掉表头
            for (int i = 1; i < cats.size(); i++) {
                categories[i - 1] = cats.get(i)[0] + " - " + cats.get(i)[1];
            }
        } catch (Exception e) { categories = new String[]{"加载失败"}; }

        // 表单字段
        JTextField idField   = new JTextField(15);
        JTextField nameField = new JTextField(15);
        JComboBox<String> catBox = new JComboBox<>(categories);
        JTextField unitField = new JTextField(10);
        JTextField purField  = new JTextField(10);
        JTextField saleField = new JTextField(10);
        JTextField shelfField = new JTextField(10);

        addFormRow(dialog, gbc, 0, "商品ID：", idField);
        addFormRow(dialog, gbc, 1, "商品名称：", nameField);
        addFormRow(dialog, gbc, 2, "分类：", catBox);
        addFormRow(dialog, gbc, 3, "规格单位：", unitField);
        addFormRow(dialog, gbc, 4, "进价：", purField);
        addFormRow(dialog, gbc, 5, "售价：", saleField);
        addFormRow(dialog, gbc, 6, "保质期（天）：", shelfField);

        JButton submitBtn = new JButton("确认添加");
        gbc.gridx = 1; gbc.gridy = 7;
        dialog.add(submitBtn, gbc);

        submitBtn.addActionListener(e -> {
            String catStr = ((JComboBox<?>) catBox).getSelectedItem().toString();
            int catId = Integer.parseInt(catStr.split(" - ")[0]);

            try {
                String err = product.addProductGUI(
                        idField.getText().trim(), nameField.getText().trim(), catId,
                        unitField.getText().trim(), new BigDecimal(purField.getText().trim()),
                        new BigDecimal(saleField.getText().trim()), Integer.parseInt(shelfField.getText().trim()));
                if (err == null) {
                    JOptionPane.showMessageDialog(dialog, "添加成功！");
                    dialog.dispose();
                } else {
                    JOptionPane.showMessageDialog(dialog, err, "错误", JOptionPane.ERROR_MESSAGE);
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "请检查数字格式！", "错误", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ==================== 修改商品对话框 ====================

    private void showUpdateProductDialog() {
        String id = JOptionPane.showInputDialog(this, "请输入要修改的商品ID：");
        if (id == null || id.isBlank()) return;

        // 先查当前信息，用于预填和校验
        String[] cur;
        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT product_name, category_id, spec_unit, purchase_price, sale_price, shelf_life " +
                "FROM product WHERE product_id = ?")) {
            ps.setString(1, id);
            java.sql.ResultSet rs = ps.executeQuery();
            if (!rs.next()) { JOptionPane.showMessageDialog(this, "商品不存在！"); return; }
            cur = new String[]{
                rs.getString("product_name"),
                String.valueOf(rs.getInt("category_id")),
                rs.getString("spec_unit"),
                rs.getBigDecimal("purchase_price").toString(),
                rs.getBigDecimal("sale_price").toString(),
                String.valueOf(rs.getInt("shelf_life"))
            };
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "查询失败：" + e.getMessage()); return;
        }

        JDialog dialog = new JDialog(this, "修改商品 - " + id, true);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // 预填当前值，让用户看到原值再改
        JTextField nameField = new JTextField(cur[0], 15);
        JTextField catField   = new JTextField(cur[1], 10);
        JTextField unitField  = new JTextField(cur[2], 10);
        JTextField purField   = new JTextField(cur[3], 10);
        JTextField saleField  = new JTextField(cur[4], 10);
        JTextField shelfField = new JTextField(cur[5], 10);

        addFormRow(dialog, gbc, 0, "名称：", nameField);
        addFormRow(dialog, gbc, 1, "分类ID：", catField);
        addFormRow(dialog, gbc, 2, "规格：", unitField);
        addFormRow(dialog, gbc, 3, "进价：", purField);
        addFormRow(dialog, gbc, 4, "售价：", saleField);
        addFormRow(dialog, gbc, 5, "保质期（天）：", shelfField);

        JButton submitBtn = new JButton("确认修改");
        gbc.gridx = 1; gbc.gridy = 6;
        dialog.add(submitBtn, gbc);

        submitBtn.addActionListener(e -> {
            String err = product.updateProductGUI(id,
                    nameField.getText().trim(), catField.getText().trim(), unitField.getText().trim(),
                    purField.getText().trim(), saleField.getText().trim(), shelfField.getText().trim());
            if (err == null) {
                JOptionPane.showMessageDialog(dialog, "修改成功！");
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, err, "错误", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ==================== 删除商品对话框 ====================

    private void showDeleteProductDialog() {
        String id = JOptionPane.showInputDialog(this, "请输入要删除的商品ID：");
        if (id == null || id.isBlank()) return;
        int confirm = JOptionPane.showConfirmDialog(this,
                "确定要删除商品 " + id + " 吗？\n（有销售记录的商品无法删除）",
                "确认删除", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        String err = product.deleteProductGUI(id);
        if (err == null) {
            JOptionPane.showMessageDialog(this, "删除成功！");
        } else {
            JOptionPane.showMessageDialog(this, err, "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ==================== 库存管理对话框 ====================

    private void showUpdateStockDialog() {
        String id = JOptionPane.showInputDialog(this, "请输入商品ID：");
        if (id == null || id.isBlank()) return;

        // 先查当前库存信息
        String[] cur;
        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT p.product_name, i.stock_qty, i.max_stock, i.min_stock " +
                "FROM product p JOIN inventory i ON p.product_id = i.product_id " +
                "WHERE p.product_id = ?")) {
            ps.setString(1, id);
            java.sql.ResultSet rs = ps.executeQuery();
            if (!rs.next()) { JOptionPane.showMessageDialog(this, "商品不存在或没有库存记录！"); return; }
            cur = new String[]{
                rs.getString("product_name"),
                rs.getBigDecimal("stock_qty").toString(),
                rs.getBigDecimal("max_stock").toString(),
                rs.getBigDecimal("min_stock").toString()
            };
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "查询失败：" + e.getMessage()); return;
        }

        JDialog dialog = new JDialog(this, "库存管理 - " + cur[0], true);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField qtyField = new JTextField(cur[1], 10);
        JTextField maxField = new JTextField(cur[2], 10);
        JTextField minField = new JTextField(cur[3], 10);

        addFormRow(dialog, gbc, 0, "库存数量：", qtyField);
        addFormRow(dialog, gbc, 1, "库存上限：", maxField);
        addFormRow(dialog, gbc, 2, "库存下限：", minField);

        JButton submitBtn = new JButton("确认修改");
        gbc.gridx = 1; gbc.gridy = 3;
        dialog.add(submitBtn, gbc);

        submitBtn.addActionListener(e -> {
            String err = product.updateStockGUI(id,
                    qtyField.getText().trim(), maxField.getText().trim(), minField.getText().trim());
            if (err == null) {
                JOptionPane.showMessageDialog(dialog, "库存修改成功！");
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, err, "错误", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ==================== 录入销售对话框 ====================

    private void showAddSaleDialog() {
        String id = JOptionPane.showInputDialog(this, "请输入商品ID：");
        if (id == null || id.isBlank()) return;

        // 先查商品信息展示给用户
        String info;
        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT p.product_name, p.sale_price, i.stock_qty " +
                "FROM product p JOIN inventory i ON p.product_id = i.product_id " +
                "WHERE p.product_id = ?")) {
            ps.setString(1, id);
            java.sql.ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                JOptionPane.showMessageDialog(this, "商品不存在或没有库存记录！"); return;
            }
            info = String.format("商品：%s | 售价：%.2f | 当前库存：%.2f",
                    rs.getString("product_name"), rs.getDouble("sale_price"), rs.getDouble("stock_qty"));
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "查询失败：" + e.getMessage()); return;
        }

        String qtyStr = JOptionPane.showInputDialog(this, info + "\n请输入销售数量：");
        if (qtyStr == null || qtyStr.isBlank()) return;

        try {
            BigDecimal qty = new BigDecimal(qtyStr);
            String err = product.addSaleGUI(id, qty);
            if (err == null) {
                JOptionPane.showMessageDialog(this, "录入成功！");
            } else {
                JOptionPane.showMessageDialog(this, err, "错误", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "数量格式无效！", "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ==================== 用户管理对话框 ====================

    private void showAddUserDialog() {
        JDialog dialog = new JDialog(this, "添加用户", true);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField nameField = new JTextField(12);
        JPasswordField pwdField = new JPasswordField(12);
        String[] roles = {"管理员", "销售员", "采购员"};
        JComboBox<String> roleBox = new JComboBox<>(roles);

        addFormRow(dialog, gbc, 0, "用户名：", nameField);
        addFormRow(dialog, gbc, 1, "密码：", pwdField);
        addFormRow(dialog, gbc, 2, "角色：", roleBox);

        JButton submitBtn = new JButton("确认添加");
        gbc.gridx = 1; gbc.gridy = 3;
        dialog.add(submitBtn, gbc);

        submitBtn.addActionListener(e -> {
            String name = nameField.getText().trim();
            String pwd = new String(pwdField.getPassword());
            String role = ((JComboBox<?>) roleBox).getSelectedItem().toString();
            String err = user.addUserGUI(name, pwd, role);
            if (err == null) {
                JOptionPane.showMessageDialog(dialog, "用户创建成功！");
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, err, "错误", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showChangeRoleDialog() {
        String name = JOptionPane.showInputDialog(this, "请输入要修改角色的用户名：");
        if (name == null || name.isBlank()) return;
        if (name.equals(currentUser)) {
            JOptionPane.showMessageDialog(this, "不能修改自己的角色！", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String[] roles = {"管理员", "销售员", "采购员"};
        String newRole = (String) JOptionPane.showInputDialog(this,
                "请选择新角色：", "修改角色", JOptionPane.QUESTION_MESSAGE,
                null, roles, roles[0]);
        if (newRole == null) return;

        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "UPDATE user SET role = ? WHERE username = ?")) {
            ps.setString(1, newRole);
            ps.setString(2, name);
            int rows = ps.executeUpdate();
            JOptionPane.showMessageDialog(this, rows > 0 ? "角色修改成功！" : "用户不存在！");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "修改失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showDeleteUserDialog() {
        String name = JOptionPane.showInputDialog(this, "请输入要删除的用户名：");
        if (name == null || name.isBlank()) return;
        if (name.equals(currentUser)) {
            JOptionPane.showMessageDialog(this, "不能删除自己！", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "确定要删除用户 " + name + " 吗？", "确认删除", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM user WHERE username = ?")) {
            ps.setString(1, name);
            int rows = ps.executeUpdate();
            JOptionPane.showMessageDialog(this, rows > 0 ? "用户已删除！" : "用户不存在！");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "删除失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ==================== 工具方法 ====================

    /** 在对话框里加一行：标签 + 输入组件 */
    private void addFormRow(JDialog dialog, GridBagConstraints gbc, int y, String label, JComponent comp) {
        gbc.gridx = 0; gbc.gridy = y;
        dialog.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.gridy = y;
        dialog.add(comp, gbc);
    }
}
