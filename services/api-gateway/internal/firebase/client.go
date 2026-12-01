package firebase

import (
	"cloud.google.com/go/firestore"
	"context"
	"errors"
	sdk "firebase.google.com/go/v4"
	"firebase.google.com/go/v4/auth"
	gatewayauth "github.com/elrayn96/qrcode_generator/services/api-gateway/internal/auth"
	"google.golang.org/api/option"
)

type Client struct {
	Auth       *auth.Client
	DB         *firestore.Client
	DailyQuota int
}

func Open(ctx context.Context, project, credentials string) (*Client, error) {
	if project == "" {
		return nil, errors.New("Firebase project ID required")
	}
	var opts []option.ClientOption
	if credentials != "" {
		opts = append(opts, option.WithCredentialsFile(credentials))
	}
	app, err := sdk.NewApp(ctx, &sdk.Config{ProjectID: project}, opts...)
	if err != nil {
		return nil, err
	}
	a, err := app.Auth(ctx)
	if err != nil {
		return nil, err
	}
	db, err := app.Firestore(ctx)
	if err != nil {
		return nil, err
	}
	return &Client{Auth: a, DB: db}, nil
}
func (c *Client) Verify(ctx context.Context, token string) (string, error) {
	t, e := c.Auth.VerifyIDTokenAndCheckRevoked(ctx, token)
	if e != nil {
		if auth.IsCertificateFetchFailed(e) {
			return "", gatewayauth.ErrUnavailable
		}
		if auth.IsIDTokenInvalid(e) || auth.IsIDTokenExpired(e) || auth.IsIDTokenRevoked(e) || auth.IsUserDisabled(e) || auth.IsUserNotFound(e) {
			return "", gatewayauth.ErrUnauthorized
		}
		return "", gatewayauth.ErrUnavailable
	}
	return t.UID, nil
}
func (c *Client) Close() error { return c.DB.Close() }
