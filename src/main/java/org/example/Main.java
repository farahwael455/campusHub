package org.example;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.example.singleton.DatabaseManager;
import org.example.models.User;
@SpringBootApplication
public class Main {
 public static void main(String[] args) throws Exception {
  DatabaseManager db=DatabaseManager.getInstance();db.createTables();db.createPasswordsTable();
  db.addUser(new User(1,"Farah","Student",true));db.addUser(new User(10,"Admin","Admin",true));db.addUser(new User(20,"Sara","Student",true));db.addUser(new User(30,"Faculty","Faculty",true));db.addUser(new User(40,"Staff","Staff",false));
  db.savePassword(1,"Farah123");db.savePassword(10,"Admin123");db.savePassword(20,"Sara123");db.savePassword(30,"Faculty123");db.savePassword(40,"Staff123");
  SpringApplication.run(Main.class,args);
  System.out.println("Open CampusHub: http://localhost:8080");
 }
}
