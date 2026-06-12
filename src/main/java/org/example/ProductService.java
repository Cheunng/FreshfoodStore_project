package org.example;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 负责所有商品、库存、销售、日志的数据库操作
 *
 * 包含的方法（按菜单编号）：
 *   通用工具：query() —— 执行查询并自动打印
 *   菜单 1：listProducts() —— 查 v_product_detail 视图
 *   菜单 2：stockStatus() —— 查 v_stock_status 视图
 *   菜单 3：restockAlert() —— 查 v_restock_alert 视图
 *   菜单 4：addProduct() —— 添加商品 + 初始化库存（带事务）
 *   菜单 5：updateProduct() —— 修改商品信息
 *   菜单 6：deleteProduct() —— 删除商品 + 库存（带事务）
 *   菜单 7：showLog() —— 查 product_log 表
 *   菜单 8：updateStock() —— 修改库存数量/上下限
 *   菜单10：listSales() —— 查 v_sales_detail 视图
 *
 *   菜单11：addSale() —— 录入销售（触发器自动扣库存）
 *
 * 安全措施：
 *   所有用户输入用 PreparedStatement + ? 占位符，防止SQL注入
 *   涉及多表INSERT/DELETE用事务（setAutoCommit + commit + rollback）
 *   所有数字解析用 try-catch 包裹，输入非法值不会崩溃
 */
public class ProductService {

    private final Connection conn;

    public ProductService(Connection conn) {
        this.conn = conn;
    }

    // ==================== GUI 支持方法 ====================

    /**
     * 执行 SELECT 并返回数据（给 GUI 用，不打印）
     * @return List<String[]> 每行是一个 String 数组，第一行是列名
     */
    public List<String[]> queryToList(String sql) throws SQLException {
        List<String[]> result = new ArrayList<>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            int cols = rs.getMetaData().getColumnCount();
            // 第一行存列名
            String[] headers = new String[cols];
            for (int i = 0; i < cols; i++) {
                headers[i] = rs.getMetaData().getColumnName(i + 1);
            }
            result.add(headers);
            // 后续行存数据
            while (rs.next()) {
                String[] row = new String[cols];
                for (int i = 0; i < cols; i++) {
                    row[i] = rs.getString(i + 1);
                }
                result.add(row);
            }
        }
        return result;
    }

    /** GUI 版添加商品：参数直接传入，不用控制台输入，返回 null 表示成功，否则返回错误信息 */
    public String addProductGUI(String id, String name, int catId, String unit,
                                BigDecimal purchase, BigDecimal sale, int shelf) {
        try {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO product VALUES (?,?,?,?,?,?,?)")) {
                ps.setString(1, id); ps.setString(2, name); ps.setInt(3, catId);
                ps.setString(4, unit); ps.setBigDecimal(5, purchase);
                ps.setBigDecimal(6, sale); ps.setInt(7, shelf);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO inventory(product_id, stock_qty, max_stock, min_stock) VALUES (?,0,0,0)")) {
                ps.setString(1, id);
                ps.executeUpdate();
            }
            conn.commit();
            return null;
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            if (e.getMessage().contains("PRIMARY") || e.getMessage().contains("Duplicate"))
                return "该商品ID已存在！";
            if (e.getMessage().contains("foreign") || e.getMessage().contains("FOREIGN"))
                return "分类ID不存在！";
            return e.getMessage();
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    /** GUI 版修改商品：跳过空值不修改，返回 null 表示成功 */
    public String updateProductGUI(String id, String name, String catIdStr, String unit,
                                   String purchaseStr, String saleStr, String shelfStr) {
        StringBuilder set = new StringBuilder();
        List<Object> values = new ArrayList<>();
        if (name != null && !name.isBlank())     { set.append("product_name=?,");   values.add(name); }
        if (catIdStr != null && !catIdStr.isBlank()) {
            try { set.append("category_id=?,"); values.add(Integer.parseInt(catIdStr)); }
            catch (NumberFormatException e) { return "分类ID格式无效"; }
        }
        if (unit != null && !unit.isBlank())     { set.append("spec_unit=?,");      values.add(unit); }
        if (purchaseStr != null && !purchaseStr.isBlank()) {
            try { set.append("purchase_price=?,"); values.add(new BigDecimal(purchaseStr)); }
            catch (NumberFormatException e) { return "进价格式无效"; }
        }
        if (saleStr != null && !saleStr.isBlank()) {
            try { set.append("sale_price=?,"); values.add(new BigDecimal(saleStr)); }
            catch (NumberFormatException e) { return "售价格式无效"; }
        }
        if (shelfStr != null && !shelfStr.isBlank()) {
            try { set.append("shelf_life=?,"); values.add(Integer.parseInt(shelfStr)); }
            catch (NumberFormatException e) { return "保质期格式无效"; }
        }
        if (values.isEmpty()) return "未修改任何字段";
        set.setLength(set.length() - 1);
        String sql = "UPDATE product SET " + set + " WHERE product_id=?";
        values.add(id);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < values.size(); i++) ps.setObject(i + 1, values.get(i));
            int rows = ps.executeUpdate();
            if (rows == 0) return "商品不存在！";
            return null;
        } catch (SQLException e) {
            if (e.getMessage().contains("foreign")) return "分类ID不存在！";
            return e.getMessage();
        }
    }

    /** GUI 版删除商品：返回 null 表示成功 */
    public String deleteProductGUI(String id) {
        try {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM inventory WHERE product_id = ?")) {
                ps.setString(1, id); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM product WHERE product_id = ?")) {
                ps.setString(1, id);
                if (ps.executeUpdate() > 0) { conn.commit(); return null; }
                else { conn.rollback(); return "商品不存在！"; }
            }
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            if (e.getMessage().contains("foreign")) return "该商品有销售记录，无法删除！";
            return e.getMessage();
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    /** GUI 版库存修改 */
    public String updateStockGUI(String productId, String qtyStr, String maxStr, String minStr) {
        StringBuilder set = new StringBuilder();
        List<Object> values = new ArrayList<>();
        if (qtyStr != null && !qtyStr.isBlank()) {
            try { set.append("stock_qty=?,"); values.add(new BigDecimal(qtyStr)); }
            catch (NumberFormatException e) { return "数量格式无效"; }
        }
        if (maxStr != null && !maxStr.isBlank()) {
            try { set.append("max_stock=?,"); values.add(new BigDecimal(maxStr)); }
            catch (NumberFormatException e) { return "上限格式无效"; }
        }
        if (minStr != null && !minStr.isBlank()) {
            try { set.append("min_stock=?,"); values.add(new BigDecimal(minStr)); }
            catch (NumberFormatException e) { return "下限格式无效"; }
        }
        if (values.isEmpty()) return "未修改任何字段";
        set.setLength(set.length() - 1);
        String sql = "UPDATE inventory SET " + set + " WHERE product_id=?";
        values.add(productId);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < values.size(); i++) ps.setObject(i + 1, values.get(i));
            ps.executeUpdate();
            return null;
        } catch (SQLException e) { return e.getMessage(); }
    }

    /** GUI 版录入销售：返回 null 表示成功 */
    public String addSaleGUI(String productId, BigDecimal qty) {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT p.product_name, p.sale_price, i.stock_qty " +
                "FROM product p JOIN inventory i ON p.product_id = i.product_id " +
                "WHERE p.product_id = ?")) {
            ps.setString(1, productId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) return "商品不存在或没有库存记录！";
            BigDecimal price = rs.getBigDecimal("sale_price");
            double stock = rs.getDouble("stock_qty");
            if (qty.compareTo(BigDecimal.ZERO) <= 0) return "数量必须大于0！";
            if (qty.compareTo(BigDecimal.valueOf(stock)) > 0) return "库存不足！当前库存：" + stock;
            BigDecimal amount = qty.multiply(price);
            String saleId = UUID.randomUUID().toString().replace("-", "").substring(0, 24);
            try (PreparedStatement is = conn.prepareStatement(
                    "INSERT INTO sales(sale_id, product_id, sale_qty, sale_amount) VALUES (?,?,?,?)")) {
                is.setString(1, saleId); is.setString(2, productId);
                is.setBigDecimal(3, qty); is.setBigDecimal(4, amount);
                is.executeUpdate();
                return null;
            }
        } catch (SQLException e) { return e.getMessage(); }
    }

    // ==================== 通用查询打印 ====================

    /**
     * 通用的 SELECT 打印器
     *
     * 不用给每张表单独写打印代码。自动读取 ResultSet 的列数，
     * 全部列用 tab 隔开输出，结果为空时打印"（暂无数据）"。
     *
     * @param sql    要执行的 SELECT 语句（硬编码，无注入风险）
     * @param header 打印在表格上面的列名（用 \t 隔开）
     */
    public void query(String sql, String header) throws SQLException {
        // Statement 比 PreparedStatement 少占资源，适合硬编码的简单查询
        // try-with-resources 确保用完后 ResultSet 和 Statement 都会自动关闭
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("\n" + header);
            System.out.println("─".repeat(50));

            // ResultSetMetaData 可以拿到这张结果集有多少列，不用手动数
            int cols = rs.getMetaData().getColumnCount();
            int rows = 0;

            // while (rs.next()) 逐行移动游标
            while (rs.next()) {
                // 每列的值用 tab 隔开，最后一列后面多一个 tab（不影响显示）
                for (int i = 1; i <= cols; i++) {
                    System.out.print(rs.getString(i) + "\t");
                }
                System.out.println();
                rows++;
            }

            if (rows == 0) System.out.println("（暂无数据）");
            System.out.println();
        }
    }

    // ==================== 菜单对应的查询方法 ====================

    /** 菜单1：查看所有商品
     *
     * 用 v_product_detail 视图，这个视图故意不包含 purchase_price（进价），
     * 这样销售员看到商品列表时不会看到敏感的进价信息 */
    public void listProducts() throws SQLException {
        query("SELECT * FROM v_product_detail ORDER BY product_id",
                "商品ID\t名称\t分类\t规格\t售价\t保质期");
    }

    /** 菜单2：库存状态
     *  v_stock_status 视图把 product 和 inventory 两个表 JOIN 在一起，
     *  并自动判断库存是"充足"还是"不足" */
    public void stockStatus() throws SQLException {
        query("SELECT * FROM v_stock_status",
                "商品名\t库存量\t最大\t最小\t状态");
    }

    /** 菜单3：低库存告警
     *  v_restock_alert 视图只显示库存低于最低库存的商品，
     *  并帮你算出了"需补货量 = 最低库存 - 当前库存" */
    public void restockAlert() throws SQLException {
        query("SELECT * FROM v_restock_alert",
                "商品名\t当前库存\t最低库存\t需补货量");
    }

    /** 菜单7：操作日志
     *
     *  product_log 表的数据由触发器自动写入，不用Java手动插。
     *  只显示最近20条，按时间倒序（最新在前） */
    public void showLog() throws SQLException {
        query("SELECT * FROM product_log ORDER BY action_time DESC LIMIT 20",
                "ID\t商品ID\t动作\t时间");
    }

    /** 菜单10：销售记录
     *  v_sales_detail 视图把 sales 和 product 两张表 JOIN 起来，
     *  可以看到销售记录里不仅有ID，还有商品名称 */
    public void listSales() throws SQLException {
        query("SELECT * FROM v_sales_detail ORDER BY sale_date DESC LIMIT 20",
                "销售ID\t商品名\t数量\t金额\t日期");
    }

    // ==================== 菜单4：添加商品 ====================

    /**
     * 添加一个商品，同时初始化库存为0
     *
     * 为什么用事务？
     *   两步操作：INSERT product → INSERT inventory
     *   如果第一步成功、第二步失败，就会有一个没有库存记录的"孤儿商品"
     *   事务保证两句同生共死：要么都成功（commit），要么都撤销（rollback）
     */
    public void addProduct() {
        // 先展示有哪些分类，免得用户乱填category_id
        try {
            System.out.println("\n可用分类：");
            query("SELECT * FROM category", "分类ID\t分类名");
        } catch (SQLException ignored) { /* 展示失败不碍事，继续 */ }

        // 收集用户输入
        String id       = Input.read("商品ID：");
        String name     = Input.read("商品名称：");
        int    catId    = Input.readInt("分类ID：");
        String unit     = Input.read("规格单位：");
        BigDecimal purchase = Input.readDecimal("进价：");
        BigDecimal sale     = Input.readDecimal("售价：");
        int    shelf    = Input.readInt("保质期（天）：");

        try {
            // ★ 事务开始：关掉自动提交
            // 接下来所有 executeUpdate() 都不会立刻生效
            conn.setAutoCommit(false);

            // 第一步：插入商品表
            // PreparedStatement 的 ? 占位符 + setXxx() 防止SQL注入
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO product VALUES (?,?,?,?,?,?,?)")) {
                ps.setString(1, id);
                ps.setString(2, name);
                ps.setInt(3, catId);
                ps.setString(4, unit);
                ps.setBigDecimal(5, purchase);   // 进价
                ps.setBigDecimal(6, sale);       // 售价
                ps.setInt(7, shelf);             // 保质期天数
                ps.executeUpdate();   // 这里还没真正生效
            }

            // 第二步：建立库存记录（初始数量=0，上下限=0，需要管理员尽快设置）
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO inventory(product_id, stock_qty, max_stock, min_stock) VALUES (?,0,0,0)")) {
                ps.setString(1, id);
                ps.executeUpdate();   // 这里也还没真正生效
            }

            // 两句话都执行成功 → 提交事务，一起生效
            conn.commit();
            System.out.println("添加成功！（触发器已自动记录日志，库存初始为0请尽快设置）\n");

        } catch (SQLException e) {
            // ★ 任何一句失败 → 回滚，之前做的全部撤销
            try { conn.rollback(); } catch (SQLException ignored) {}

            // 根据错误信息给用户友好的中文提示
            if (e.getMessage().contains("PRIMARY") || e.getMessage().contains("Duplicate")) {
                System.out.println("该商品ID已存在！\n");
            } else if (e.getMessage().contains("foreign") || e.getMessage().contains("FOREIGN")) {
                System.out.println("分类ID不存在！\n");
            } else {
                System.out.println("添加失败：" + e.getMessage() + "\n");
            }
        } finally {
            // ★ 无论成功还是失败，恢复自动提交模式
            // 否则后续所有操作都会处于事务中，commit/rollback逻辑全乱套
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    // ==================== 菜单5：修改商品信息 ====================

    /**
     * 修改商品信息
     *
     * 先查出当前信息显示给用户，再让用户输入新值。
     * 新值留空（回车跳过）就不改那个字段。
     *
     * 安全要点：
     *   动态拼 SET 子句，但列名是硬编码的，值用 ? 占位符 + setObject() 填入。
     *   这就防止了 SQL 注入：用户输入的商品名里有单引号也不会破坏 SQL 结构。
     */
    public void updateProduct() {
        String id = Input.read("要修改的商品ID：");

        // 先查出当前的所有字段值，显示给用户看
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM product WHERE product_id = ?")) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) { System.out.println("商品不存在！\n"); return; }

            // 用 printf 格式化输出当前信息
            System.out.printf("\n当前：名称=%s | 分类=%d | 规格=%s | 进价=%.2f | 售价=%.2f | 保质期=%d天\n\n",
                    rs.getString("product_name"), rs.getInt("category_id"),
                    rs.getString("spec_unit"), rs.getDouble("purchase_price"),
                    rs.getDouble("sale_price"), rs.getInt("shelf_life"));
        } catch (SQLException e) {
            System.out.println("查询失败：" + e.getMessage() + "\n"); return;
        }

        // 让用户输入新值，留空=跳过
        String name     = Input.read("新名称（回车跳过）：");
        String catId    = Input.read("新分类ID（回车跳过）：");
        String unit     = Input.read("新规格（回车跳过）：");
        String purchase = Input.read("新进价（回车跳过）：");
        String sale     = Input.read("新售价（回车跳过）：");
        String shelf    = Input.read("新保质期（回车跳过）：");

        // ★ 动态拼 SET 子句
        // 列名是写死的（product_name、category_id…），不受用户输入影响
        // 值放在 List<Object> 里，后面用 setObject() 安全填入
        StringBuilder set = new StringBuilder();
        List<Object> values = new ArrayList<>();

        if (!name.isBlank())     { set.append("product_name=?,");   values.add(name); }
        if (!catId.isBlank())    {
            try { set.append("category_id=?,"); values.add(Integer.parseInt(catId)); }
            catch (NumberFormatException e) { System.out.println("分类ID无效，跳过。"); }
        }
        if (!unit.isBlank())     { set.append("spec_unit=?,");      values.add(unit); }
        if (!purchase.isBlank()) {
            try { set.append("purchase_price=?,"); values.add(new BigDecimal(purchase)); }
            catch (NumberFormatException e) { System.out.println("进价无效，跳过。"); }
        }
        if (!sale.isBlank())     {
            try { set.append("sale_price=?,"); values.add(new BigDecimal(sale)); }
            catch (NumberFormatException e) { System.out.println("售价无效，跳过。"); }
        }
        if (!shelf.isBlank())    {
            try { set.append("shelf_life=?,"); values.add(Integer.parseInt(shelf)); }
            catch (NumberFormatException e) { System.out.println("保质期无效，跳过。"); }
        }

        // 所有字段都跳过了，什么都不改
        if (values.isEmpty()) { System.out.println("未修改任何字段。\n"); return; }

        // 去掉末尾多余的逗号：product_name=?,spec_unit=?,  →  去掉最后那个,
        set.setLength(set.length() - 1);

        // 拼完整SQL：UPDATE product SET product_name=?,spec_unit=? WHERE product_id=?
        String sql = "UPDATE product SET " + set + " WHERE product_id=?";
        values.add(id);   // WHERE 条件最后一个?的值

        // PreparedStatement 的 setObject() 会根据值的实际类型自动处理
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < values.size(); i++) {
                ps.setObject(i + 1, values.get(i));   // 第i+1个?填入第i个值
            }
            ps.executeUpdate();
            System.out.println("修改成功！（触发器已自动记录日志）\n");
        } catch (SQLException e) {
            // 给用户友好的错误提示
            if (e.getMessage().contains("foreign") || e.getMessage().contains("FOREIGN")) {
                System.out.println("分类ID不存在！\n");
            } else {
                System.out.println("修改失败：" + e.getMessage() + "\n");
            }
        }
    }

    // ==================== 菜单6：删除商品 ====================

    /**
     * 删除商品（同时删除库存记录）
     *
     * 为什么先删库存再删商品？
     *   因为外键关系：inventory.product_id → product.product_id
     *   先删子表（inventory）再删父表（product），否则外键约束会拒绝删除
     *
     * 为什么用事务？
     *   和 addProduct 同理：如果删了库存但删商品失败，库存就白删了
     *   事务保证两条 DELETE 要么都成功要么都撤销
     */
    public void deleteProduct() {
        String id = Input.read("要删除的商品ID：");
        try {
            conn.setAutoCommit(false);   // ★ 事务开始

            // 第一步：删除库存记录（子表）
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM inventory WHERE product_id = ?")) {
                ps.setString(1, id);
                ps.executeUpdate();   // 0行也没关系，等第二步判断
            }

            // 第二步：删除商品记录（父表）
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM product WHERE product_id = ?")) {
                ps.setString(1, id);
                int rows = ps.executeUpdate();

                if (rows > 0) {
                    // 商品存在，删除成功 → 提交
                    conn.commit();
                    System.out.println("删除成功！\n");
                } else {
                    // 商品不存在 → 回滚（撤销刚刚删掉的库存）
                    conn.rollback();
                    System.out.println("商品不存在！\n");
                }
            }
        } catch (SQLException e) {
            // 有销售记录引用这个商品 → 外键阻止删除
            // 回滚恢复刚才删掉的库存
            try { conn.rollback(); } catch (SQLException ignored) {}

            if (e.getMessage().contains("foreign") || e.getMessage().contains("FOREIGN")) {
                System.out.println("该商品有销售记录，无法删除！\n");
            } else {
                System.out.println("删除失败：" + e.getMessage() + "\n");
            }
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    // ==================== 菜单8：库存管理 ====================

    /**
     * 修改某个商品的库存数量和上下限
     *
     * 先 JOIN product 和 inventory 查当前状态，再让用户输入新值（回车跳过）
     */
    public void updateStock() {
        String productId = Input.read("商品ID：");

        // 查当前库存信息，顺便确认商品存在
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT p.product_name, i.stock_qty, i.max_stock, i.min_stock " +
                "FROM product p JOIN inventory i ON p.product_id = i.product_id " +
                "WHERE p.product_id = ?")) {
            ps.setString(1, productId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                System.out.println("商品不存在或没有库存记录！\n"); return;
            }

            System.out.printf("\n当前：%s | 库存=%.2f | 上限=%.2f | 下限=%.2f\n\n",
                    rs.getString("product_name"), rs.getDouble("stock_qty"),
                    rs.getDouble("max_stock"), rs.getDouble("min_stock"));
        } catch (SQLException e) {
            System.out.println("查询失败：" + e.getMessage() + "\n"); return;
        }

        // 输入新值（回车跳过）
        String qtyStr = Input.read("新库存数量（回车跳过）：");
        String maxStr = Input.read("新库存上限（回车跳过）：");
        String minStr = Input.read("新库存下限（回车跳过）：");

        // 动态拼 SET 子句（只改用户填了的字段）
        StringBuilder set = new StringBuilder();
        List<Object> values = new ArrayList<>();

        if (!qtyStr.isBlank()) {
            try { set.append("stock_qty=?,"); values.add(new BigDecimal(qtyStr)); }
            catch (NumberFormatException e) { System.out.println("库存数量无效，跳过。"); }
        }
        if (!maxStr.isBlank()) {
            try { set.append("max_stock=?,"); values.add(new BigDecimal(maxStr)); }
            catch (NumberFormatException e) { System.out.println("库存上限无效，跳过。"); }
        }
        if (!minStr.isBlank()) {
            try { set.append("min_stock=?,"); values.add(new BigDecimal(minStr)); }
            catch (NumberFormatException e) { System.out.println("库存下限无效，跳过。"); }
        }

        if (values.isEmpty()) { System.out.println("未修改任何字段。\n"); return; }
        set.setLength(set.length() - 1);   // 去掉末尾逗号

        String sql = "UPDATE inventory SET " + set + " WHERE product_id=?";
        values.add(productId);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < values.size(); i++) {
                ps.setObject(i + 1, values.get(i));
            }
            ps.executeUpdate();
            System.out.println("库存修改成功！\n");
        } catch (SQLException e) {
            System.out.println("修改失败：" + e.getMessage() + "\n");
        }
    }

    // ==================== 菜单11：录入销售 ====================

    /**
     * 录入一笔销售
     *
     * 流程：
     *   1. 查商品信息（名称、售价、库存）
     *   2. 让用户输入销售数量
     *   3. 校验：数量必须大于0，且不能超过库存
     *   4. INSERT 进 sales 表 → 触发器 tr_sales_reduce_stock 自动扣减库存
     *
     * sale_id 用 UUID 生成（32位16进制），取前24位，
     * 碰撞概率极低，学生项目不用担心重复
     *
     * 注意：查库存到 INSERT 之间有时间差，多用户并发可能超卖。
     * 但这是单用户控制台程序，不存在并发问题。
     */
    public void addSale() {
        String productId = Input.read("商品ID：");

        // 查询商品信息和当前库存
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT p.product_name, p.sale_price, i.stock_qty " +
                "FROM product p JOIN inventory i ON p.product_id = i.product_id " +
                "WHERE p.product_id = ?")) {
            ps.setString(1, productId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                System.out.println("商品不存在或没有库存记录！\n"); return;
            }

            String name = rs.getString("product_name");
            BigDecimal price = rs.getBigDecimal("sale_price");   // 售价
            double stock = rs.getDouble("stock_qty");            // 当前库存
            System.out.printf("商品：%s | 售价：%.2f | 当前库存：%.2f\n", name, price, stock);

            // 输入销售数量
            BigDecimal qty = Input.readDecimal("销售数量：");

            // compareTo：返回 -1(小于) / 0(等于) / 1(大于)
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                System.out.println("数量必须大于0！\n"); return;
            }
            if (qty.compareTo(BigDecimal.valueOf(stock)) > 0) {
                System.out.println("库存不足！当前库存：" + stock + "\n"); return;
            }

            // 计算销售金额 = 数量 × 单价
            BigDecimal amount = qty.multiply(price);

            // 生成唯一销售ID
            // UUID → "a1b2c3d4-e5f6-..." → 去掉横线 → 取前24位
            String saleId = UUID.randomUUID().toString().replace("-", "").substring(0, 24);

            // INSERT 销售记录，触发器 tr_sales_reduce_stock 会自动扣减库存
            try (PreparedStatement is = conn.prepareStatement(
                    "INSERT INTO sales(sale_id, product_id, sale_qty, sale_amount) VALUES (?,?,?,?)")) {
                is.setString(1, saleId);
                is.setString(2, productId);
                is.setBigDecimal(3, qty);
                is.setBigDecimal(4, amount);
                is.executeUpdate();
                System.out.printf("录入成功！销售金额：%.2f（触发器已自动扣减库存）\n\n", amount);
            }
        } catch (SQLException e) {
            System.out.println("录入失败：" + e.getMessage() + "\n");
        }
    }
}
