package com.labnex.app.helpers;

/**
 * @author mmarif
 */
public class Constants {

	public static final int maximumFileViewerSize = 3 * 1024 * 1024;
	public static final String downloadNotificationChannelId = "dl_channel";

	// Intent extra keys
	public static final String INTENT_EXTRA_SOURCE = "source";
	public static final String INTENT_EXTRA_PROJECT_ID = "projectId";
	public static final String INTENT_EXTRA_ID = "id";
	public static final String INTENT_EXTRA_GROUP_ID = "groupId";
	public static final String INTENT_EXTRA_TYPE = "type";
	public static final String INTENT_EXTRA_SEARCH = "search";
	public static final String INTENT_EXTRA_MERGE_REQUEST_IID = "mergeRequestIid";
	public static final String INTENT_EXTRA_USER_ID = "userId";
	public static final String INTENT_EXTRA_BRANCH = "branch";
	public static final String INTENT_EXTRA_MODE = "mode";
	public static final String INTENT_EXTRA_FILENAME = "filename";
	public static final String INTENT_EXTRA_FILE_CONTENT = "fileContent";
	public static final String INTENT_EXTRA_FILE_CONTENT_FROM_ACTIVITY = "fileContentFromActivity";
	public static final String INTENT_EXTRA_FILE_EXTENSION = "fileExtension";
	public static final String INTENT_EXTRA_SOURCE_BRANCH = "sourceBranch";
	public static final String INTENT_EXTRA_TARGET_BRANCH = "targetBranch";
	public static final String INTENT_EXTRA_MR_TITLE = "mrTitle";
	public static final String INTENT_EXTRA_FROM_CREATE_FILE = "fromCreateFile";
	public static final String INTENT_EXTRA_OPEN_ACCOUNTS_BOTTOM_SHEET = "openAccountsBottomSheet";
	public static final String INTENT_EXTRA_PROJECT_NAME = "projectName";
	public static final String INTENT_EXTRA_PATH = "path";
	public static final String INTENT_EXTRA_INSTANCE_URL = "instanceUrl";
	public static final String INTENT_EXTRA_GO_TO_SECTION = "goToSection";
	public static final String INTENT_EXTRA_GO_TO_SECTION_TYPE = "goToSectionType";
	public static final String INTENT_EXTRA_PROJECT = "project";

	// Source values
	public static final String SOURCE_MR = "mr";
	public static final String SOURCE_GROUP = "group";
	public static final String SOURCE_PROJECT = "project";
	public static final String SOURCE_PROJECT_DETAIL = "project_detail";
	public static final String SOURCE_CREATE_MR = "create_mr";
	public static final String SOURCE_CREATE_FILE = "create_file";
	public static final String SOURCE_MY_MERGE_REQUESTS = "my_merge_requests";
	public static final String SOURCE_APP_SETTINGS = "app_settings";
	public static final String SOURCE_ACCOUNTS = "accounts";
	public static final String SOURCE_MR_DETAIL = "mr_detail";
	public static final String SOURCE_MR_COMMENT = "mr_comment";
	public static final String SOURCE_LABELS = "labels";
	public static final String SOURCE_MEMBERS = "members";
	public static final String SOURCE_ADD_ACCOUNT = "add_account";
	public static final String SOURCE_ISSUE = "issue";
	public static final String SOURCE_MERGE_REQUEST = "merge_request";
	public static final String SOURCE_PROJECTS = "projects";
	public static final String SOURCE_STARRED = "starred";
	public static final String SOURCE_SNIPPETS = "snippets";
	public static final String SOURCE_MY_ISSUES = "my_issues";
	public static final String SOURCE_HOME = "home";
	public static final String SOURCE_FORKS = "forks";

	// Type values
	public static final String TYPE_SOURCE = "source";
	public static final String TYPE_TARGET = "target";

	// Scope values
	public static final String SCOPE_ALL = "all";
	public static final String SCOPE_CREATED_BY_ME = "created_by_me";
	public static final String SCOPE_ASSIGNED_TO_ME = "assigned_to_me";

	// State values
	public static final String STATE_OPENED = "opened";
	public static final String STATE_MERGED = "merged";
	public static final String STATE_CLOSED = "closed";

	// Common values
	public static final String VALUE_YES = "yes";
}
