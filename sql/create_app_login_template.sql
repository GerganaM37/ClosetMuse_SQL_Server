/*
  OPTIONAL: Run while connected to the master database using a Windows
  administrator account, after enabling SQL Server and Windows Authentication
  (Mixed Mode) and restarting the SQL Server service.

  Replace the sample password with a strong, private password before running.
  Never commit this file with a real password to GitHub.
*/
USE master;
GO
CREATE LOGIN closetmuse_app
WITH PASSWORD = N'REPLACE_WITH_A_STRONG_PASSWORD',
     CHECK_POLICY = ON,
     CHECK_EXPIRATION = OFF;
GO
USE ClosetMuse;
GO
CREATE USER closetmuse_app FOR LOGIN closetmuse_app;
GO
ALTER ROLE db_datareader ADD MEMBER closetmuse_app;
ALTER ROLE db_datawriter ADD MEMBER closetmuse_app;
ALTER ROLE db_ddladmin ADD MEMBER closetmuse_app;
GO
