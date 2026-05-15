# Smart-Grid
Hello! This is my Database Management System (DBMS) project. Below is the breakdown of the project structure and the technologies used in each directory.

📂 Project Structure
smart grid and load shedding management: This folder contains the core logic of the application, developed using Java.

smart_grid: This directory manages the backend data and contains the SQL/Database scripts and configurations.

smart_grid_project: This folder holds the web interface files, including PHP for server-side scripting, along with HTML and CSS for the design and layout.

🛠️ Tech Stack
Backend: Java
Database: MySQL (XAMPP)
Web Frontend: HTML, CSS, PHP
Tools: Apache NetBeans, VS Code
🚀 Setup and Installation
Follow these steps to set up the project on your local machine:
1. Database Configuration
Open XAMPP Control Panel and start the Apache and MySQL modules.
Go to phpMyAdmin (http://localhost/phpmyadmin).
Create a new database and import the table structures from the /smart_grid folder.
2. Java Backend Setup
Open the project in Apache NetBeans.
To connect the Java application to the database, you must add the JDBC Driver:
Download the mysql-connector-j-9.0.0.jar (or your specific version).
Right-click on the Libraries folder in your project.
Select Add JAR/Folder and choose the downloaded .jar file.
Once the library is added, the Java code will be able to communicate with your MySQL database.
3. Web Interface (Frontend) Setup
Navigate to your XAMPP installation directory (usually C:\xampp\htdocs).
Create a folder named smart_grid_project.
Copy all the PHP, HTML, and CSS files from the repository into this folder.
4. Running the Project
To view the web interface, open your browser and go to:

http://localhost/smart_grid_project/index.php
The system will now be fully integrated, showing data from your database through the web UI and Java backend.
