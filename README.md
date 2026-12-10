# ClosetMuse – настройка за Microsoft SQL Server (Windows)

## Важно
- Приложението е Java Swing desktop приложение, не уебсайт.
- SQL Server Developer и SSMS трябва да са инсталирани отделно.
- Проектът вече е пренасочен от SQLite към Microsoft SQL Server JDBC.
- Не изтривайте стария `closetmuse.db`, докато не потвърдите, че новата база работи.

## 1. Създаване на таблиците
1. Отворете SSMS и се свържете към `localhost` с Windows Authentication.
2. Изберете базата `ClosetMuse`.
3. Отворете `sql/setup.sql` чрез File > Open > File.
4. Проверете горе в падащото меню, че е избрана базата `ClosetMuse`, после натиснете Execute.

## 2. Създаване на SQL потребител за Java
Java приложението използва SQL Server Authentication. За локална учебна среда:
1. В SSMS: десен бутон върху името на сървъра > Properties > Security.
2. Изберете `SQL Server and Windows Authentication mode`.
3. Натиснете OK и рестартирайте услугата SQL Server (MSSQLSERVER) от SQL Server Configuration Manager или Services.
4. Отворете нова заявка към `master` и изпълнете `sql/create_app_login_template.sql`, като първо замените примерната парола.
5. В SQL Server Configuration Manager проверете, че TCP/IP е включен за Protocols for MSSQLSERVER; рестартирайте SQL Server след промяна. При стандартна инсталация проверете TCP порт 1433.

## 3. Настройване на връзката
1. Копирайте `database.properties.example` като `database.properties` в основната папка на проекта (до `pom.xml`).
2. Попълнете `db.user=closetmuse_app` и същата парола, която сте задали в SSMS.
3. Не качвайте `database.properties` в GitHub. Той вече е включен в `.gitignore`.

## 4. Импортиране на старите артикули
В качения архив има три записа в SQLite базата. След като таблиците са създадени, изпълнете `sql/import_existing_clothes.sql` еднократно в SSMS. Скриптът запазва ID-тата 6, 7 и 8 и задава относителни пътища към изображенията в проекта.

## 5. Стартиране на Java приложението
От основната папка (тази с `pom.xml`) изпълнете:

```powershell
mvn clean compile
mvn exec:java
```

Изисква се JDK 21 или по-нова съвместима версия.

## 6. Премахване на фон от снимки (по избор)
Python средата `.venv` от Mac не се пренася към Windows. Инсталирайте Python 3, после в PowerShell от основната папка изпълнете:

```powershell
python -m pip install -r requirements.txt
```

Ако Python/rembg не е инсталиран, основните функции на гардероба ще работят, но премахването на фон няма да е налично, докато не се инсталират зависимостите.
---

## Автор

**Име:** Гергaна Емилова Манова  
**Факултетен номер:** 24180111  
**Специалност:** Бизнес информатика
**Група:** 1973