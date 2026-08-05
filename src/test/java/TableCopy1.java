import java.nio.file.*;
import java.sql.*;
import java.util.*;
import org.apache.logging.log4j.*;
import jp.co.extreme.base.log.*;
import jp.co.extreme.base.log.log4j.*;
import jp.co.extreme.sql.*;
import jp.co.extreme.sql.context.*;
import jp.co.extreme.module.xdts.common.XdtsConstants.*;
import jp.co.extreme.module.xdts.model.*;
import jp.co.extreme.module.xdts.server.*;


/**
 * Copy tables to a different database product.
 */
public class TableCopy1 {

  public static void main(String[] args) throws Exception {
    // Creating Log4j
    Logger l4jLogger = LogManager.getLogger();
    // Wrapping log4j
    BsLogger logger = new BsLoggerLog4j(l4jLogger);

    // Create temporary directory.
    Path userHomePath = Paths.get(System.getProperty("user.home"));
    Path destDirPath = Files.createTempDirectory(userHomePath, "db-utility-");
    logger.info("destDirPath="+destDirPath);

    // Copy source : H2 Database Engine
    String url1 = "jdbc:h2:file:./db/h2/sakila;IFEXISTS=TRUE";
    String user1 = "admin";
    String password1 = "AdminPw";
    Class.forName("org.h2.Driver");

    // Copy destination : HSQLDB
    String url2 = "jdbc:hsqldb:file:" + destDirPath + "/hsqldb/sakila;";
    String user2 = "admin";
    String password2 = "AdminPw";
    Class.forName("org.hsqldb.jdbcDriver");

    // Create condition
    XdtsProcessCondition processCondition = new XdtsProcessCondition();
    processCondition.commitMode = CommitMode.AUTO;
    processCondition.recreateTable = true;
    processCondition.truncateTable = true;
    processCondition.copyRow = true;
    processCondition.ignoreException = false;
    processCondition.errorFilePath = destDirPath + "/log/error.log";
    processCondition.schemaObjectList = new ArrayList<>();

    // Open connection and execute table copy.
    try (Connection conn1 = DriverManager.getConnection(url1, user1, password1);
        Connection conn2 = DriverManager.getConnection(url2, user2, password2)) {

      SqlConnection sqlConn1 = SqlUtil.createWrappedConnection(conn1);
      SqlConnection sqlConn2 = SqlUtil.createWrappedConnection(conn2);

      copyRow(sqlConn1, sqlConn2, processCondition, logger);

      sqlConn2.commit();
      logger.info("It is completed.");
    } catch (Exception ex) {
      logger.error(ex);;
    }
  }


  /** copyRow */
  public static void copyRow(SqlConnection sqlConn1, SqlConnection sqlConn2, XdtsProcessCondition processCondition, BsLogger logger) throws Exception {
    SqlContext sqlContext = sqlConn1.getSqlContext();
    List<String> tableNameList = sqlContext.getTableNameList(sqlConn1);
    logger.info("Number of tables="+tableNameList.size());
    for (String tableName : tableNameList) {
      logger.info("tableName="+tableName);
      XdtsSchemaObject schemaObject = new XdtsSchemaObject(tableName);
      processCondition.schemaObjectList.add(schemaObject);
    }

    XdtsRowCopier rowCopier = new XdtsRowCopier();
    rowCopier.setLogger(logger);
    rowCopier.copyRow(sqlConn1, sqlConn2, processCondition.schemaObjectList, processCondition);
  }

}