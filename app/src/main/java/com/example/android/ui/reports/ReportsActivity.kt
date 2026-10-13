package com.example.android.ui.reports

import android.app.DatePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.android.R
import com.example.android.SavingCentsApp
import com.example.android.data.entity.BudgetGoal
import com.example.android.data.entity.Category
import com.example.android.databinding.ActivityReportsBinding
import com.example.android.util.Money
import com.example.android.util.Session
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max

/**
 * Final-POE reporting screen. Shows two things the prototype lacked:
 *
 *  1. A bar graph of spend per category over a user-selectable date range, with
 *     the minimum / maximum monthly goals overlaid as limit lines.
 *  2. A visual "budget band" gauge of how the user is doing against their goals
 *     over the current month.
 */
class ReportsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReportsBinding

    private var categories: List<Category> = emptyList()
    private var goal: BudgetGoal? = null

    private var fromDate: LocalDate = LocalDate.now().withDayOfMonth(1)
    private var toDate: LocalDate = LocalDate.now()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        configureChart()

        binding.fromDateButton.setOnClickListener { pickDate(isFrom = true) }
        binding.toDateButton.setOnClickListener { pickDate(isFrom = false) }
        renderPeriodButtons()

        loadData()
    }

    private fun loadData() {
        val userId = Session.currentUserId ?: run { finish(); return }
        val db = (application as SavingCentsApp).database
        lifecycleScope.launch {
            categories = withContext(Dispatchers.IO) { db.categoryDao().getForUser(userId) }
            goal = withContext(Dispatchers.IO) { db.goalDao().getForUser(userId) }
            renderMonthlyStatus(userId)
            renderChart(userId)
        }
    }

    // ----- Bullet 2: visual goal status over the past month --------------------

    private fun renderMonthlyStatus(userId: Long) {
        val today = LocalDate.now()
        val monthStart = today.withDayOfMonth(1)
        binding.statusMonthLabel.text =
            "${today.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${today.year}"

        lifecycleScope.launch {
            val db = (application as SavingCentsApp).database
            val spent = withContext(Dispatchers.IO) {
                db.expenseDao().totalSpent(userId, monthStart.toEpochDay(), today.toEpochDay())
            }
            val g = goal
            if (g == null) {
                binding.goalProgress.setValues(0, 0, spent)
                binding.statusMessage.text = getString(R.string.reports_no_goals)
                binding.statusMessage.setTextColor(color(R.color.brand_text))
                binding.statusDetail.text = getString(R.string.reports_no_goals_detail)
                return@launch
            }

            binding.goalProgress.setValues(g.minCents, g.maxCents, spent)
            val (msgRes, colorRes) = when (binding.goalProgress.currentStatus()) {
                GoalProgressView.Status.UNDER -> R.string.reports_status_under to R.color.brand_accent
                GoalProgressView.Status.OVER -> R.string.reports_status_over to R.color.brand_error
                else -> R.string.reports_status_within to R.color.brand_primary
            }
            binding.statusMessage.text = getString(msgRes)
            binding.statusMessage.setTextColor(color(colorRes))
            binding.statusDetail.text = getString(
                R.string.reports_status_detail,
                Money.format(spent),
                Money.format(g.minCents),
                Money.format(g.maxCents)
            )
        }
    }

    // ----- Bullet 1: spend-per-category graph with goal overlay ----------------

    private fun configureChart() {
        with(binding.barChart) {
            description.isEnabled = false
            legend.isEnabled = false
            setScaleEnabled(false)
            setPinchZoom(false)
            setDrawValueAboveBar(true)
            setFitBars(true)
            axisRight.isEnabled = false
            axisLeft.axisMinimum = 0f
            axisLeft.setDrawGridLines(true)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            xAxis.granularity = 1f
        }
    }

    private fun renderChart(userId: Long) {
        lifecycleScope.launch {
            val db = (application as SavingCentsApp).database
            val spend = withContext(Dispatchers.IO) {
                db.expenseDao().spendByCategory(userId, fromDate.toEpochDay(), toDate.toEpochDay())
            }
            val byId = categories.associateBy { it.id }
            // Keep only categories that actually have spend in the window.
            val rows = spend.mapNotNull { s -> byId[s.categoryId]?.let { it to s.totalCents } }

            if (rows.isEmpty()) {
                binding.barChart.clear()
                binding.barChart.visibility = View.INVISIBLE
                binding.chartEmpty.visibility = View.VISIBLE
                return@launch
            }
            binding.barChart.visibility = View.VISIBLE
            binding.chartEmpty.visibility = View.GONE

            val labels = ArrayList<String>()
            val entries = ArrayList<BarEntry>()
            val colors = ArrayList<Int>()
            rows.forEachIndexed { index, (category, totalCents) ->
                labels.add(category.name)
                entries.add(BarEntry(index.toFloat(), Money.toRand(totalCents)))
                colors.add(parseColor(category.colorHex))
            }

            val dataSet = BarDataSet(entries, getString(R.string.reports_graph_heading)).apply {
                setColors(colors)
                valueTextSize = 10f
                valueTextColor = color(R.color.brand_text)
            }
            binding.barChart.data = BarData(dataSet).apply { barWidth = 0.6f }
            binding.barChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            binding.barChart.xAxis.labelCount = labels.size

            applyGoalLines(maxBarRand = entries.maxOf { it.y })
            binding.barChart.invalidate()
            binding.barChart.animateY(600)
        }
    }

    private fun applyGoalLines(maxBarRand: Float) {
        val axis = binding.barChart.axisLeft
        axis.removeAllLimitLines()
        val g = goal ?: run {
            axis.resetAxisMaximum()
            return
        }
        val minRand = Money.toRand(g.minCents)
        val maxRand = Money.toRand(g.maxCents)

        axis.axisMaximum = max(maxRand, maxBarRand) * 1.15f
        axis.addLimitLine(
            LimitLine(minRand, getString(R.string.reports_limit_min, Money.format(g.minCents))).apply {
                lineColor = color(R.color.brand_accent)
                lineWidth = 2f
                textColor = color(R.color.brand_text)
                textSize = 10f
            }
        )
        axis.addLimitLine(
            LimitLine(maxRand, getString(R.string.reports_limit_max, Money.format(g.maxCents))).apply {
                lineColor = color(R.color.brand_error)
                lineWidth = 2f
                textColor = color(R.color.brand_text)
                textSize = 10f
            }
        )
    }

    // ----- Period selection ----------------------------------------------------

    private fun pickDate(isFrom: Boolean) {
        val d = if (isFrom) fromDate else toDate
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val picked = LocalDate.of(year, month + 1, day)
                if (isFrom) fromDate = picked else toDate = picked
                if (fromDate.isAfter(toDate)) {
                    // Keep the range sane by swapping rather than erroring out.
                    val tmp = fromDate; fromDate = toDate; toDate = tmp
                }
                renderPeriodButtons()
                Session.currentUserId?.let { renderChart(it) }
            },
            d.year, d.monthValue - 1, d.dayOfMonth
        ).show()
    }

    private fun renderPeriodButtons() {
        binding.fromDateButton.text = fromDate.toString()
        binding.toDateButton.text = toDate.toString()
    }

    private fun color(resId: Int): Int = ContextCompat.getColor(this, resId)

    private fun parseColor(hex: String): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(Color.GRAY)
}
