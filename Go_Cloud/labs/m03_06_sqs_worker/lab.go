package worker

import "context"

// Message is one SQS message. Deleting it by its Receipt means "done".
// A message that is not deleted comes back after the queue's visibility timeout.
type Message struct{ Body, Receipt string }

type Queue interface {
	// Receive waits up to 20 seconds for messages. An empty result is normal.
	Receive(ctx context.Context) ([]Message, error)
	Delete(ctx context.Context, receipt string) error
}

// s3Event is the part of an S3 notification that the worker needs.
type s3Event struct {
	Records []struct {
		S3 struct {
			Object struct {
				Key string `json:"key"`
			} `json:"object"`
		} `json:"s3"`
	} `json:"Records"`
}

// ObjectKeys returns the file names in an S3 notification. S3 URL-encodes them:
// "red flower.csv" arrives as "red+flower.csv". The test message that S3 sends when you
// connect the queue has no Records: return no keys and no error. Invalid JSON is an error.
func ObjectKeys(body string) ([]string, error) {
	// TODO
	return nil, nil
}

// Run receives and handles messages, one at a time, until ctx is cancelled.
//
//  1. Delete a message only after handle succeeded for every key in it.
//  2. If a key fails or the body is invalid, do not delete. Log it and go on with the next message.
//  3. If Receive fails, wait 1 second before the next try, or return at once on shutdown.
//  4. On shutdown, finish the message in progress, including its Delete, and start no other.
//  5. Give each message at most 20 seconds.
func Run(ctx context.Context, q Queue, handle func(ctx context.Context, key string) error) {
	// TODO
}
