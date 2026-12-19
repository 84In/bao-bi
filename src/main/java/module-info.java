module com.stapimex.baobi {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires com.zaxxer.hikari;
    requires org.mariadb.jdbc;
    requires atlantafx.base;
    requires org.checkerframework.checker.qual;
    requires java.prefs;
    requires java.net.http;

    opens com.stapimex.baobi to javafx.fxml;
//    opens com.stapimex.baobi.controller to javafx.fxml;
    opens com.stapimex.baobi.model to javafx.base;

    exports com.stapimex.baobi;
}