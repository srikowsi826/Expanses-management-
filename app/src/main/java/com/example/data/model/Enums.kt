package com.example.data.model

enum class ProjectType(val label: String, val labelTa: String) {
    FIXED_AMOUNT("Fixed Amount", "நிலையான தொகை"),
    RENT_BASIS("Rent Basis", "வாடகை அடிப்படை"),
    WORK_BASED_FIXED("Work-Based Fixed", "வேலை அடிப்படை")
}

enum class ProjectStatus(val label: String, val labelTa: String) {
    ACTIVE("Active", "செயலில்"),
    COMPLETED("Completed", "முடிந்தது"),
    ON_HOLD("On Hold", "நிறுத்தி வைக்கப்பட்டது")
}

enum class TransactionType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense"),
    ADVANCE("Advance")
}

enum class ExpenseCategory(val label: String, val labelTa: String) {
    LABOUR("Labour", "கூலி"),
    FOOD("Food", "உணவு"),
    CRANE("Crane Rent", "கிரேன் வாடகை"),
    TRACTOR("Tractor Rent", "டிராக்டர் வாடகை"),
    PETROL("Petrol", "பெட்ரோல்"),
    DIESEL("Diesel", "டீசல்"),
    VEHICLE_MAINTENANCE("Vehicle Maintenance", "வாகன பராமரிப்பு"),
    TRAVEL("Travel", "பயணம்"),
    MATERIAL("Materials", "பொருட்கள்"),
    OTHER_VEHICLE("Other Vehicle", "பிற வாகனம்"),
    MISC("Miscellaneous", "பல்வகை")
}

enum class PaymentMethod(val label: String, val labelTa: String) {
    CASH("Cash", "ரொக்கம்"),
    BANK("Bank Transfer", "வங்கி"),
    UPI("UPI", "யூபிஐ"),
    CHEQUE("Cheque", "காசோலை")
}

enum class VehicleType(val label: String, val labelTa: String) {
    CRANE("Crane", "கிரேன்"),
    TRACTOR("Tractor", "டிராக்டர்"),
    LORRY("Lorry", "லாரி"),
    OTHER("Other", "பிற")
}

enum class FuelType(val label: String) {
    DIESEL("Diesel"),
    PETROL("Petrol"),
    CNG("CNG"),
    ELECTRIC("Electric")
}

enum class VehicleStatus(val label: String, val labelTa: String) {
    ACTIVE("Active", "இயக்கத்தில்"),
    MAINTENANCE("In Service", "பழுதுபார்ப்பு"),
    IDLE("Idle", "ஓய்வு")
}

enum class VehicleExpenseCategory(val label: String, val labelTa: String) {
    DIESEL("Diesel", "டீசல்"),
    PETROL("Petrol", "பெட்ரோல்"),
    MAINTENANCE("Maintenance", "பராமரிப்பு"),
    REPAIR("Repair", "பழுது"),
    SERVICE("Service", "சர்வீஸ்"),
    TRAVEL("Travel", "பயணம்"),
    OTHER("Other", "பிற")
}

enum class EmployeeType(val label: String, val labelTa: String) {
    PERMANENT("Permanent", "நிரந்தர பணியாளர்"),
    DAILY_WAGE("Daily Labour", "தினக்கூலி")
}

enum class AttendanceStatus(val label: String, val shortCode: String, val labelTa: String) {
    PRESENT("Present", "P", "வருகை"),
    HALF_DAY("Half-Day", "H", "அரை நாள்"),
    ABSENT("Absent", "A", "விடுமுறை"),
    LEAVE("Leave", "L", "அனுமதி")
}

enum class AdvanceDirection(val label: String) {
    RECEIVED_FROM_CLIENT("Client Advance"),
    GIVEN_TO_EMPLOYEE("Employee Advance")
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    TAMIL("ta", "தமிழ்")
}

enum class DateFilter(val label: String, val labelTa: String) {
    TODAY("Today", "இன்று"),
    WEEK("7 Days", "7 நாட்கள்"),
    MONTH("Month", "மாதம்"),
    YEAR("Year", "ஆண்டு"),
    FY("FY 26-27", "நிதி ஆண்டு"),
    ALL("All", "அனைத்தும்")
}
