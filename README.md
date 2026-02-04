# Billing System Using Java

A desktop billing system built with Java Swing. Create bills, save them as PDF with date-time filenames, and explore or modify existing bills from the app UI.

## Features
- Item selection with quantity/unit and auto-filled rate
- Search and filter items
- Generate bill preview
- Save bill as PDF + data file in `out/bills`
- Explore saved bills and open PDFs
- Modify saved bills and apply changes to regenerate the PDF
- UPI QR generated dynamically for UPI ID `9032930667@ibl`

## Project Structure
```
billing_system_using_java/
README.md
BillingApp.java
out/
bills/
```

## Run
1. Open a terminal in `C:\Users\prash\OneDrive\Desktop\billing_system_using_java`.
2. Compile:
```
javac -d out BillingApp.java
```
3. Run:
```
java -cp out com.nhce.billing.BillingApp
```

## Notes
- Bills are stored in `out/bills` as `YYYYMMDD_HHMMSS.pdf` with a matching `.bill.txt` data file.
- Use the Explore/Modify tab to open or edit saved bills.
- The UPI QR image is fetched from an online QR image service at runtime.
