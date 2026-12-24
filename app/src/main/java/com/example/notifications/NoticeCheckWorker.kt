package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class NoticeCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (Firebase.auth.currentUser == null) {
            return Result.success()
        }
        return try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val snap = db.collection("notices")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(15)
                .get()
                .await()

            val items = snap.documents.map { doc ->
                NoticeSnapshotItem(
                    id = doc.id,
                    title = doc.getString("title").orEmpty(),
                    body = doc.getString("body").orEmpty(),
                    tag = doc.getString("tag") ?: "নোটিশ",
                    isUrgent = doc.getBoolean("urgent") ?: false,
                    updatedAtMillis = doc.getTimestamp(
                        "updatedAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )?.toDate()?.time ?: 0L,
                )
            }

            NoticeNotificationHelper.processNotices(applicationContext, items)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NoticeCheckWorker", "Background notice check failed: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "amar_union_notice_check_periodic"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<NoticeCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
