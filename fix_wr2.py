content = open('app/src/main/java/com/elite/sch/app/ui/screens/plan/WorkoutRow.kt', 'r', encoding='utf-8').read()

# Fix the date format pattern
content = content.replace(
    "DateTimeFormatter.ofPattern('EEEE, d \\'de\\' MMMM', Locale.forLanguageTag('pt-BR'))",
    'DateTimeFormatter.ofPattern("EEEE, d \'de\' MMMM", Locale.forLanguageTag("pt-BR"))'
)

# Fix Regex pattern
content = content.replace(
    "Regex('\\\\s+\\\\d+\\\\s*min$')",
    'Regex("\\\\s+\\\\d+\\\\s*min$")'
)

with open('app/src/main/java/com/elite/sch/app/ui/screens/plan/WorkoutRow.kt', 'w', encoding='utf-8') as f:
    f.write(content)
print('Done')