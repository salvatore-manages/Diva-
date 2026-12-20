CREATE TABLE "diva_ai_usage" (
	"user_id" text,
	"day" text,
	"count" integer NOT NULL,
	CONSTRAINT "diva_ai_usage_pkey" PRIMARY KEY("user_id","day")
);
--> statement-breakpoint
CREATE TABLE "diva_workspaces" (
	"user_id" text PRIMARY KEY,
	"revision" integer NOT NULL,
	"data" jsonb NOT NULL
);
