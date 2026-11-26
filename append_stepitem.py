content = '''@Composable
private fun renderStepGroup(
    group: StepGroup,
    stepIndex: Int,
    modifier: Modifier
) {
    EliteCard(
        shape = EliteShape.md,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, EliteColors.LineStrong, EliteShape.md)
            .testTag("step_group_$stepIndex")
    ) {
        Row(
            modifier = Modifier
                .padding(EliteSpacing.md)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(EliteColors.OliveSoft.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = EliteColors.Olive,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(EliteSpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${group.repetitions} séries",
                    style = EliteTypography.title.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
                    color = EliteColors.TextStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${group.runLine} / ${group.walkLine}",
                    style = EliteTypography.subtitle.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                    color = EliteColors.TextMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(EliteSpacing.xs))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = EliteColors.Olive
            ) {
                Text(
                    text = group.badge,
                    style = EliteTypography.badge.copy(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.132.sp),
                    color = EliteColors.OnPrimary,
                    modifier = Modifier.padding(horizontal = EliteSpacing.sm, vertical = EliteSpacing.xxs)
                )
            }
        }
    }
}
'''
with open('app/src/main/java/com/elite/sch/app/ui/components/CommonComponents.kt', 'a', encoding='utf-8') as f:
    f.write('\n' + content)
print('Part 2 Done')