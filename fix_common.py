import re

content = open('app/src/main/java/com/elite/sch/app/ui/components/CommonComponents.kt', 'r', encoding='utf-8').read()

# Find the end of the original file (before the duplicate additions)
# Look for the first occurrence of the duplicate StepItemView
pattern = r'(@Composable\nfun StepItemView\([^}]+\n}\n)\n(@Composable\nfun StepItemView\([^}]+\n}\n)'

# Replace EliteColors and EliteTypography with correct references
replacements = {
    'EliteColors.Brass': 'Brass',
    'EliteColors.Olive': 'Olive',
    'EliteColors.OliveSoft': 'OliveSoft',
    'EliteColors.Card': 'Card',
    'EliteColors.TextMuted': 'TextMuted',
    'EliteColors.LineStrong': 'LineStrong',
    'EliteColors.TextStrong': 'Text',
    'EliteColors.TextMedium': 'TextMuted',
    'EliteColors.OnPrimary': 'OnOlive',
    'EliteTypography.title': 'MaterialTheme.typography.titleMedium',
    'EliteTypography.subtitle': 'MaterialTheme.typography.labelMedium',
    'EliteTypography.badge': 'MaterialTheme.typography.labelSmall',
}

for old, new in replacements.items():
    content = content.replace(old, new)

# Fix labelSmall copy - remove the copy since it already has the right settings
content = content.replace(
    'MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)',
    'MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)'
)

with open('app/src/main/java/com/elite/sch/app/ui/components/CommonComponents.kt', 'w', encoding='utf-8') as f:
    f.write(content)

print('Done replacements')