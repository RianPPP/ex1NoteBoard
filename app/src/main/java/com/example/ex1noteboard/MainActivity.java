package com.example.ex1noteboard;


import android.content.ClipData;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.DragEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ScrollView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText editTextNote;
    private Button buttonAdd;
    private LinearLayout notesContainer;
    private ImageView trashBin;
    private FrameLayout overlayFrame;
    private View dragOverlay;
    private ScrollView scrollView;

    private List<NoteData> notesList;
    private int noteIdCounter = 0;
    private NoteData lastDeletedNote;
    private int lastDeletedPosition;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        setupToolbar();
        setupEventListeners();
        setupDragAndDrop();

        notesList = new ArrayList<>();
    }

    private void initializeViews() {
        editTextNote = findViewById(R.id.editTextNote);
        buttonAdd = findViewById(R.id.buttonAdd);
        notesContainer = findViewById(R.id.notesContainer);
        trashBin = findViewById(R.id.trashBin);
        overlayFrame = findViewById(R.id.overlayFrame);
        scrollView = findViewById(R.id.scrollView);

        // Initially disable the add button
        buttonAdd.setEnabled(false);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("My Note Board");
        }
    }

    private void setupEventListeners() {
        // Button click listener
        buttonAdd.setOnClickListener(v -> addNote());

        // Text watcher for EditText
        editTextNote.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                buttonAdd.setEnabled(s.toString().trim().length() > 0);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupDragAndDrop() {
        // Set up drag listener for trash bin
        trashBin.setOnDragListener(new View.OnDragListener() {
            @Override
            public boolean onDrag(View v, DragEvent event) {
                switch (event.getAction()) {
                    case DragEvent.ACTION_DRAG_STARTED:
                        showDragOverlay();
                        return true;
                    case DragEvent.ACTION_DRAG_ENTERED:
                        trashBin.setColorFilter(Color.RED);
                        return true;
                    case DragEvent.ACTION_DRAG_EXITED:
                        trashBin.clearColorFilter();
                        return true;
                    case DragEvent.ACTION_DROP:
                        trashBin.clearColorFilter();
                        hideDragOverlay();
                        // Get the note ID from the drag data
                        int noteId = Integer.parseInt(event.getClipData().getItemAt(0).getText().toString());
                        deleteNote(noteId);
                        return true;
                    case DragEvent.ACTION_DRAG_ENDED:
                        trashBin.clearColorFilter();
                        hideDragOverlay();
                        return true;
                }
                return false;
            }
        });
    }

    private void addNote() {
        String noteText = editTextNote.getText().toString().trim();
        if (!noteText.isEmpty()) {
            NoteData noteData = new NoteData(++noteIdCounter, noteText);
            notesList.add(noteData);

            TextView noteView = createNoteView(noteData);
            notesContainer.addView(noteView);

            editTextNote.setText("");

            // Scroll to bottom to show new note
            scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    private TextView createNoteView(NoteData noteData) {
        TextView noteView = new TextView(this);
        noteView.setText(noteData.getText());
        noteView.setId(View.generateViewId());
        noteView.setTag(noteData.getId());

        // Apply custom styling
        applyNoteStyle(noteView, false);

        // Set up long press listener for selection
        noteView.setOnLongClickListener(v -> {
            toggleNoteSelection(noteView);
            startDrag(noteView, noteData.getId());
            return true;
        });

        // Set layout parameters
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(16, 8, 16, 8);
        noteView.setLayoutParams(params);

        return noteView;
    }

    private void applyNoteStyle(TextView noteView, boolean isSelected) {
        // Apply background based on theme and selection state
        if (isSelected) {
            noteView.setBackgroundResource(R.drawable.note_background_selected);
        } else {
            if (isDarkMode()) {
                noteView.setBackgroundResource(R.drawable.note_background_dark);
                noteView.setTextColor(Color.WHITE);
            } else {
                noteView.setBackgroundResource(R.drawable.note_background_light);
                noteView.setTextColor(Color.BLACK);
            }
        }

        noteView.setPadding(24, 16, 24, 16);
        noteView.setTextSize(16);
    }

    private boolean isDarkMode() {
        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return nightModeFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    private void toggleNoteSelection(TextView noteView) {
        boolean isSelected = noteView.getTag(R.id.tag_selected) != null;
        if (isSelected) {
            noteView.setTag(R.id.tag_selected, null);
            applyNoteStyle(noteView, false);
        } else {
            noteView.setTag(R.id.tag_selected, true);
            applyNoteStyle(noteView, true);
        }
    }

    private void startDrag(TextView noteView, int noteId) {
        ClipData dragData = ClipData.newPlainText("noteId", String.valueOf(noteId));
        View.DragShadowBuilder shadowBuilder = new View.DragShadowBuilder(noteView);
        noteView.startDragAndDrop(dragData, shadowBuilder, noteView, 0);
    }

    private void showDragOverlay() {
        if (dragOverlay == null) {
            dragOverlay = new View(this);
            dragOverlay.setBackgroundColor(Color.parseColor("#40FF6B6B"));
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            dragOverlay.setLayoutParams(params);
        }
        overlayFrame.addView(dragOverlay);
        overlayFrame.setVisibility(View.VISIBLE);
    }

    private void hideDragOverlay() {
        if (dragOverlay != null) {
            overlayFrame.removeView(dragOverlay);
        }
        overlayFrame.setVisibility(View.GONE);
    }

    private void deleteNote(int noteId) {
        // Find and store the note data for undo functionality
        for (int i = 0; i < notesList.size(); i++) {
            NoteData note = notesList.get(i);
            if (note.getId() == noteId) {
                lastDeletedNote = note;
                lastDeletedPosition = i;
                notesList.remove(i);
                break;
            }
        }

        // Remove the view from the container
        for (int i = 0; i < notesContainer.getChildCount(); i++) {
            View child = notesContainer.getChildAt(i);
            if (child.getTag() != null && (Integer) child.getTag() == noteId) {
                notesContainer.removeView(child);
                break;
            }
        }

        // Show snackbar with undo option
        showUndoSnackbar();
    }

    private void showUndoSnackbar() {
        Snackbar snackbar = Snackbar.make(findViewById(R.id.main_layout),
                "Note deleted", Snackbar.LENGTH_LONG);

        snackbar.setAction("UNDO", v -> undoDelete());
        snackbar.setActionTextColor(ContextCompat.getColor(this, R.color.secondary_color));
        snackbar.show();
    }

    private void undoDelete() {
        if (lastDeletedNote != null) {
            // Restore note to the list
            notesList.add(lastDeletedPosition, lastDeletedNote);

            // Recreate and add the view
            TextView noteView = createNoteView(lastDeletedNote);
            notesContainer.addView(noteView, lastDeletedPosition);

            lastDeletedNote = null;
            lastDeletedPosition = -1;
        }
    }

    // Helper class to store note data
    private static class NoteData {
        private int id;
        private String text;

        public NoteData(int id, String text) {
            this.id = id;
            this.text = text;
        }

        public int getId() { return id; }
        public String getText() { return text; }
    }
}}
