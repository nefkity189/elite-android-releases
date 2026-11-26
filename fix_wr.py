content = open('app/src/main/java/com/elite/sch/app/ui/screens/plan/WorkoutRow.kt', 'r', encoding='utf-8').read()

# Fix 1: date format pattern
content = content.replace(
    ".format(DateTimeFormatter.ofPattern('EEEE, d \\\\'de\\\\' MMMM', Locale.forLanguageTag('pt-BR')))",
    '.format(DateTimeFormatter.ofPattern("EEEE, d \'de\' MMMM", Locale.forLanguageTag("pt-BR")))'
)

# Fix 2: text = '\ min' -> text = "${workout.duracaoMinutos} min"
content = content.replace("text = '\\\\ min',", 'text = "${workout.duracaoMinutos} min",')

# Fix 3: Regex pattern
content = content.replace("Regex('\\\\s+\\\\d+\\\\s*min$')", 'Regex("\\\\s+\\\\d+\\\\s*min$")')

with open('app/src/main/java/com/elite/sch/app/ui/screens/plan/WorkoutRow.kt', 'w', encoding='utf-8') as f:
    f.write(content)
print('Done')