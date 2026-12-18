// Copyright © Kirill Gavrilov, 2025
//
// This code is licensed under MIT license (see LICENSE.txt for details).

#ifndef ANDWINDOW_HEADER
#define ANDWINDOW_HEADER

#include "BaseWindow.h"

//! Dummy native window for Android.
//! The tool creates no real windows - EGL pbuffer surface is used instead.
class AndWindow : public BaseWindow
{

public:

  //! Empty constructor.
  AndWindow(const std::string& theTitle)
  : myTitle(theTitle) {}

  //! Destructor.
  virtual ~AndWindow() {}

  //! Return true if handle is NULL.
  virtual bool IsNull() const override { return true; }

  //! Return native handle.
  virtual NativeDrawable GetDrawable() const override { return 0; }

  //! Return native display.
  virtual NativeXDisplay* GetDisplay() const override { return 0; }

  //! Create a window handle.
  virtual bool Create() override { return true; }

  //! Close window.
  virtual void Destroy() override {}

  //! Create instance of the same class.
  virtual std::shared_ptr<BaseWindow> EmptyCopy(const std::string& theTitle) override
  {
    return std::make_shared<AndWindow>(theTitle);
  }

private:

  std::string myTitle;

};

#endif // ANDWINDOW_HEADER
